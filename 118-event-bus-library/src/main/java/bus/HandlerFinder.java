// 118-HandlerFinder.java
// Author: Furkan Yavuz Genç
// Description: Finds and checks the annotated methods of a class.

package bus;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.InaccessibleObjectException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class HandlerFinder {

    // The handle still needs the object as its first argument.
    record HandlerMethod(Class<?> eventType, MethodHandle handle, String name, int priority, boolean async) {
    }

    private HandlerFinder() {
    }

    static List<HandlerMethod> find(Class<?> type) {

        List<HandlerMethod> handlers = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        // getDeclaredMethods does not contain inherited methods, so we have to
        // visit all parent classes.
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {

                // The compiler creates bridge methods for generic classes.
                if (method.isBridge() || method.isSynthetic()) {
                    continue;
                }

                // An overridden method must not be called twice. Private methods
                // cannot be overridden and are therefore always different.
                String signature = method.getName() + Arrays.toString(method.getParameterTypes());
                boolean hidden = !Modifier.isPrivate(method.getModifiers()) && !seen.add(signature);

                if (!hidden && method.isAnnotationPresent(Subscribe.class)) {
                    handlers.add(create(method));
                }
            }
        }

        if (handlers.isEmpty()) {
            throw new IllegalArgumentException(type.getName() + " has no methods with @Subscribe.");
        }

        return handlers;
    }

    private static HandlerMethod create(Method method) {

        String name = method.getDeclaringClass().getSimpleName() + "." + method.getName();

        if (method.getParameterCount() != 1 || Modifier.isStatic(method.getModifiers())) {
            throw new IllegalArgumentException(name + " must have exactly one parameter and must not be static.");
        }

        Class<?> eventType = method.getParameterTypes()[0];

        if (eventType.isPrimitive()) {
            throw new IllegalArgumentException(name + " must use an object as parameter, for example Integer.");
        }

        try {
            method.setAccessible(true);
            Subscribe settings = method.getAnnotation(Subscribe.class);

            // A method handle is checked only once here and is faster later.
            return new HandlerMethod(eventType, MethodHandles.lookup().unreflect(method), name,
                    settings.priority(), settings.async());
        } catch (IllegalAccessException | InaccessibleObjectException e) {
            throw new IllegalArgumentException(name + " cannot be accessed.", e);
        }
    }
}
