// 135-Dependency.java
// Author: Furkan Yavuz Genç
// Description: A parameter that the container must fill.

package inject;

import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.util.List;

/*
 * Kinds:  Mailer mailer               one component
 *         List<Mailer> mailers        all components of this type
 *         Provider<Mailer> mailer     one component, but later
 */
record Dependency(Kind kind, Class<?> type, String name) {

    enum Kind {
        ONE, ALL, LATER
    }

    static Dependency of(Parameter parameter) {

        Named named = parameter.getAnnotation(Named.class);
        String name = named == null ? null : named.value();
        Class<?> type = parameter.getType();

        if (type == Provider.class) {
            return new Dependency(Kind.LATER, typeArgument(parameter), name);
        }
        // With a name, the list itself is the component.
        if (type == List.class && name == null) {
            return new Dependency(Kind.ALL, typeArgument(parameter), null);
        }

        return new Dependency(Kind.ONE, type, name);
    }

    // Provider<Mailer> -> Mailer. Generic types of parameters are still known
    // at runtime, in contrast to those of objects.
    private static Class<?> typeArgument(Parameter parameter) {

        if (parameter.getParameterizedType() instanceof ParameterizedType generic) {
            Type argument = generic.getActualTypeArguments()[0];
            if (argument instanceof WildcardType wildcard) {
                argument = wildcard.getUpperBounds()[0];
            }
            if (argument instanceof ParameterizedType inner) {
                argument = inner.getRawType();
            }
            if (argument instanceof Class<?> type) {
                return type;
            }
        }

        throw new ContainerException("The type of the parameter " + parameter + " is not clear.");
    }

    @Override
    public String toString() {
        return type.getSimpleName() + (name == null ? "" : " with the name '" + name + "'");
    }
}
