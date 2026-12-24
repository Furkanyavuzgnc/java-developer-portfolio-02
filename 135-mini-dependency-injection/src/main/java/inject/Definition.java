// 135-Definition.java
// Author: Furkan Yavuz Genç
// Description: Describes how to create a component. No object exists yet.

package inject;

import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// owner: the component with the @Provides method, or null for a class
record Definition(String name, Class<?> type, Executable creator, Definition owner, List<Dependency> dependencies,
                  boolean primary, boolean prototype) {

    // A class can define itself and more components with @Provides.
    static List<Definition> of(Class<?> type) {

        if (type.isInterface() || Modifier.isAbstract(type.getModifiers())) {
            throw new ContainerException(type.getName() + " is abstract, so no object can be created.");
        }
        if (type.isMemberClass() && !Modifier.isStatic(type.getModifiers())) {
            throw new ContainerException(type.getName() + " must be static.");
        }

        Component component = type.getAnnotation(Component.class);
        String name = component == null || component.value().isEmpty() ? defaultName(type) : component.value();
        Definition main = create(name, type, chooseConstructor(type), null, type.isAnnotationPresent(Primary.class),
                type.isAnnotationPresent(Prototype.class));

        List<Definition> all = new ArrayList<>(List.of(main));

        Arrays.stream(type.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(Provides.class))
                .sorted((a, b) -> a.getName().compareTo(b.getName()))
                .forEach(method -> all.add(ofMethod(method, main)));

        return all;
    }

    private static Definition ofMethod(Method method, Definition owner) {

        if (method.getReturnType() == void.class || method.getReturnType().isPrimitive()) {
            throw new ContainerException("The method " + describe(method) + " must return an object.");
        }

        String name = method.getAnnotation(Provides.class).value();
        return create(name.isEmpty() ? method.getName() : name, method.getReturnType(), method, owner,
                method.isAnnotationPresent(Primary.class), method.isAnnotationPresent(Prototype.class));
    }

    private static Definition create(String name, Class<?> type, Executable creator, Definition owner,
                                     boolean primary, boolean prototype) {
        creator.setAccessible(true);
        List<Dependency> dependencies = Arrays.stream(creator.getParameters()).map(Dependency::of).toList();
        return new Definition(name, type, creator, owner, dependencies, primary, prototype);
    }

    private static Constructor<?> chooseConstructor(Class<?> type) {

        Constructor<?>[] all = type.getDeclaredConstructors();

        if (all.length == 1) {
            return all[0];
        }

        List<Constructor<?>> marked = Arrays.stream(all)
                .filter(constructor -> constructor.isAnnotationPresent(Inject.class)).toList();

        if (marked.size() != 1) {
            throw new ContainerException(type.getName() + " has several constructors. Mark one of them with @Inject.");
        }

        return marked.getFirst();
    }

    private static String defaultName(Class<?> type) {
        String name = type.getSimpleName();
        return Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }

    Object newInstance(Object ownerObject, Object[] arguments) {

        try {
            Object result = switch (creator) {
                case Constructor<?> constructor -> constructor.newInstance(arguments);
                case Method method -> method.invoke(ownerObject, arguments);
            };
            if (result == null) {
                throw new ContainerException(describe(creator) + " returned null.");
            }
            return result;
        } catch (InvocationTargetException e) {
            throw new ContainerException("The component '" + name + "' could not be created: " + e.getCause(),
                    e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new ContainerException("The component '" + name + "' could not be created.", e);
        }
    }

    private static String describe(Executable executable) {
        return executable.getDeclaringClass().getSimpleName() + "." + executable.getName();
    }
}
