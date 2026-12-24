// 135-Container.java
// Author: Furkan Yavuz Genç
// Description: Creates all components, connects them and closes them at the
// end.

package inject;

import inject.Dependency.Kind;

import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/*
 * Inversion of control: classes do not create the objects they need. They only
 * name them in their constructor, and the container finds the right ones.
 *
 * Everything is checked before the first object is created. Mistakes are found
 * at the start and not days later, when a certain function is used.
 */
public final class Container implements AutoCloseable {

    private final Map<String, Definition> definitions = new LinkedHashMap<>();

    // In the order of their creation. An object always comes after the objects
    // it needs, so closing in the reverse order is correct.
    private final Map<Definition, Object> shared = new LinkedHashMap<>();
    private final Set<Definition> inCreation = new LinkedHashSet<>();
    private boolean closed;

    public static Container scan(String packageName) {
        return new Container(ClassScanner.scan(packageName));
    }

    public static Container of(Class<?>... types) {
        return new Container(Arrays.asList(types));
    }

    private Container(Collection<Class<?>> types) {

        for (Class<?> type : types) {
            for (Definition definition : Definition.of(type)) {
                if (definitions.putIfAbsent(definition.name(), definition) != null) {
                    throw new ContainerException("There are two components with the name '" + definition.name() + "'.");
                }
            }
        }

        checkDependencies();
        checkCycles();

        try {
            definitions.values().stream().filter(definition -> !definition.prototype()).forEach(this::instance);
            for (Map.Entry<Definition, Object> entry : List.copyOf(shared.entrySet())) {
                callMethods(entry.getValue(), OnStart.class);
            }
        } catch (RuntimeException e) {
            // Close what already exists, for example open files.
            try {
                close();
            } catch (ContainerException problem) {
                e.addSuppressed(problem);
            }
            throw e;
        }
    }

    // ----- Checks before the start -----

    private void checkDependencies() {
        for (Definition definition : definitions.values()) {
            for (Dependency dependency : definition.dependencies()) {
                try {
                    find(dependency);
                } catch (ContainerException e) {
                    throw new ContainerException("The component '" + definition.name() + "' needs "
                            + dependency + ". " + e.getMessage());
                }
            }
        }
    }

    // A -> B -> C -> A can never be created. This is a depth-first search.
    private void checkCycles() {
        Set<Definition> finished = new HashSet<>();
        for (Definition definition : definitions.values()) {
            visit(definition, new LinkedHashSet<>(), finished);
        }
    }

    private void visit(Definition definition, Set<Definition> path, Set<Definition> finished) {

        if (finished.contains(definition)) {
            return;
        }
        if (!path.add(definition)) {
            String cycle = path.stream().dropWhile(item -> item != definition).map(Definition::name)
                    .collect(Collectors.joining(" -> "));
            throw new ContainerException("Cycle: " + cycle + " -> " + definition.name()
                    + ". A Provider can solve this problem.");
        }

        if (definition.owner() != null) {
            visit(definition.owner(), path, finished);
        }
        for (Dependency dependency : definition.dependencies()) {
            // A provider does not need the object immediately.
            if (dependency.kind() != Kind.LATER) {
                find(dependency).forEach(next -> visit(next, path, finished));
            }
        }

        path.remove(definition);
        finished.add(definition);
    }

    // ----- Finding components -----

    // For Kind.ALL any number, otherwise exactly one
    private List<Definition> find(Dependency dependency) {

        List<Definition> candidates = definitions.values().stream()
                .filter(definition -> dependency.type().isAssignableFrom(definition.type()))
                .filter(definition -> dependency.name() == null || dependency.name().equals(definition.name()))
                .toList();

        if (dependency.kind() == Kind.ALL || candidates.size() == 1) {
            return candidates;
        }
        if (candidates.isEmpty()) {
            throw new ContainerException("There is no such component.");
        }

        List<Definition> primary = candidates.stream().filter(Definition::primary).toList();

        if (primary.size() != 1) {
            throw new ContainerException("There are several ones: " + candidates.stream().map(Definition::name)
                    .collect(Collectors.joining(", ")) + ". Use @Primary or @Named.");
        }

        return primary;
    }

    // ----- Creating components -----

    // Components can be requested by several threads through providers.
    private synchronized Object instance(Definition definition) {

        if (closed) {
            throw new ContainerException("The container is closed.");
        }

        Object existing = shared.get(definition);

        if (existing != null) {
            return existing;
        }

        // Only possible if a constructor calls a provider immediately.
        if (!inCreation.add(definition)) {
            throw new ContainerException("The component '" + definition.name()
                    + "' is needed while it is still being created.");
        }

        try {
            Object owner = definition.owner() == null ? null : instance(definition.owner());
            Object[] arguments = definition.dependencies().stream().map(this::resolve).toArray();
            Object created = definition.newInstance(owner, arguments);

            if (!definition.prototype()) {
                shared.put(definition, created);
            }
            return created;
        } finally {
            inCreation.remove(definition);
        }
    }

    private Object resolve(Dependency dependency) {
        List<Definition> found = find(dependency);
        return switch (dependency.kind()) {
            case ONE -> instance(found.getFirst());
            case ALL -> found.stream().map(this::instance).toList();
            case LATER -> (Provider<Object>) () -> instance(found.getFirst());
        };
    }

    public <T> T get(Class<T> type) {
        return get(type, null);
    }

    public <T> T get(Class<T> type, String name) {
        Dependency dependency = new Dependency(Kind.ONE, type, name);
        try {
            return type.cast(instance(find(dependency).getFirst()));
        } catch (ContainerException e) {
            throw new ContainerException("Component " + dependency + ": " + e.getMessage(), e);
        }
    }

    public <T> List<T> getAll(Class<T> type) {
        return find(new Dependency(Kind.ALL, type, null)).stream().map(this::instance).map(type::cast).toList();
    }

    // ----- Life cycle -----

    private static void callMethods(Object target, Class<? extends Annotation> annotation) {

        for (Method method : target.getClass().getDeclaredMethods()) {
            if (method.isAnnotationPresent(annotation)) {
                try {
                    method.setAccessible(true);
                    method.invoke(target);
                } catch (InvocationTargetException e) {
                    throw new ContainerException("The method " + method.getName() + " of "
                            + target.getClass().getSimpleName() + " failed: " + e.getCause(), e.getCause());
                } catch (IllegalAccessException | IllegalArgumentException e) {
                    throw new ContainerException("The method " + method.getName() + " of "
                            + target.getClass().getSimpleName() + " cannot be called.", e);
                }
            }
        }
    }

    // Closes shared components in the reverse order. Prototypes belong to
    // those who requested them. One error does not stop the others.
    @Override
    public synchronized void close() {

        if (closed) {
            return;
        }

        closed = true;
        List<ContainerException> errors = new ArrayList<>();
        Consumer<Object> closer = object -> {
            try {
                callMethods(object, OnClose.class);
            } catch (ContainerException e) {
                errors.add(e);
            }
        };

        List.copyOf(shared.values()).reversed().forEach(closer);

        if (!errors.isEmpty()) {
            ContainerException first = errors.getFirst();
            errors.stream().skip(1).forEach(first::addSuppressed);
            throw first;
        }
    }

    // The names of the components with the names of those they need.
    public Map<String, List<String>> describe() {
        Map<String, List<String>> result = new LinkedHashMap<>();
        definitions.forEach((name, definition) -> result.put(name, definition.dependencies().stream()
                .flatMap(dependency -> find(dependency).stream().map(Definition::name)).toList()));
        return result;
    }
}
