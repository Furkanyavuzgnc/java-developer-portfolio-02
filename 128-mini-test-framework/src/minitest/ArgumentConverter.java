// 128-ArgumentConverter.java
// Author: Furkan Yavuz Genç
// Description: Converts the texts of @Cases to the types of the parameters.

package minitest;

import java.util.Locale;

final class ArgumentConverter {

    private ArgumentConverter() {
    }

    static Object[] convert(String text, Class<?>[] types) {

        String[] parts = types.length == 1 ? new String[]{text} : text.split(",", -1);

        if (parts.length != types.length) {
            throw new IllegalArgumentException("Expected " + types.length + " arguments: " + text);
        }

        Object[] arguments = new Object[types.length];

        for (int i = 0; i < types.length; i++) {
            arguments[i] = convert(parts[i].strip(), types[i]);
        }

        return arguments;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object convert(String text, Class<?> type) {

        if (type == String.class) {
            return text;
        }
        if (type == int.class || type == Integer.class) {
            return Integer.valueOf(text);
        }
        if (type == long.class || type == Long.class) {
            return Long.valueOf(text);
        }
        if (type == double.class || type == Double.class) {
            return Double.valueOf(text);
        }
        if (type == boolean.class || type == Boolean.class) {
            // Boolean.valueOf would silently turn a typing mistake into false.
            return switch (text.toLowerCase(Locale.ROOT)) {
                case "true" -> true;
                case "false" -> false;
                default -> throw new IllegalArgumentException("Not a boolean: " + text);
            };
        }
        if (type.isEnum()) {
            return Enum.valueOf((Class<Enum>) type, text);
        }

        throw new IllegalArgumentException("Parameters of the type " + type.getSimpleName() + " are not supported.");
    }
}
