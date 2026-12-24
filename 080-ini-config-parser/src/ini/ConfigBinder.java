// 080-ConfigBinder.java
// Author: Furkan Yavuz Genç
// Description: Creates records from a document with reflection. The names
// and types of the record components describe the expected keys.

package ini;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ConfigBinder {

    private final IniDocument document;

    public ConfigBinder(IniDocument document) {
        this.document = document;
    }

    // Each component of the main record is one section and also a record.
    public <T extends Record> T bind(Class<T> type) {

        RecordComponent[] components = type.getRecordComponents();
        Object[] sections = new Object[components.length];

        for (int i = 0; i < components.length; i++) {
            String section = toKey(components[i].getName());
            sections[i] = bindSection(components[i].getType(), section);
        }

        return create(type, components, sections);
    }

    private <T> T bindSection(Class<T> type, String section) {

        if (!type.isRecord()) {
            throw new IniException("The section type " + type.getSimpleName() + " must be a record.");
        }

        RecordComponent[] components = type.getRecordComponents();
        Object[] values = new Object[components.length];
        Set<String> unknown = new HashSet<>(document.section(section).keySet());

        for (int i = 0; i < components.length; i++) {
            String key = toKey(components[i].getName());
            values[i] = readValue(components[i], section, key);
            unknown.remove(key);
        }

        // A typing mistake in a key should not be ignored silently.
        if (!unknown.isEmpty()) {
            throw new IniException("Unknown keys in [" + section + "]: " + String.join(", ", unknown));
        }

        return create(type, components, values);
    }

    private Object readValue(RecordComponent component, String section, String key) {

        Default defaultValue = component.getAnnotation(Default.class);

        String text = document.get(section, key).orElseGet(() -> {
            if (defaultValue == null) {
                throw new IniException("The key '" + key + "' is missing in [" + section + "].");
            }
            return defaultValue.value();
        });

        try {
            return convert(text, component.getGenericType());
        } catch (IllegalArgumentException e) {
            throw new IniException("[" + section + "] " + key + " = " + text + ": " + e.getMessage());
        }
    }

    private Object convert(String text, Type type) {

        if (type == String.class) {
            return text;
        }
        if (type == int.class) {
            return parseNumber(text).intValue();
        }
        if (type == double.class) {
            try {
                return Double.valueOf(text);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("a decimal number is expected");
            }
        }
        if (type == boolean.class) {
            return switch (text.toLowerCase(Locale.ROOT)) {
                case "true", "yes", "on", "1" -> true;
                case "false", "no", "off", "0" -> false;
                default -> throw new IllegalArgumentException("yes or no is expected");
            };
        }
        if (type == Duration.class) {
            return parseDuration(text);
        }
        if (type instanceof Class<?> enumType && enumType.isEnum()) {
            return Arrays.stream(enumType.getEnumConstants())
                    .filter(constant -> constant.toString().equalsIgnoreCase(text))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "one of " + Arrays.toString(enumType.getEnumConstants()) + " is expected"));
        }

        // The type of the list elements is only available in the generic type.
        if (type instanceof ParameterizedType list && list.getRawType() == List.class) {
            Type elementType = list.getActualTypeArguments()[0];
            return text.isBlank() ? List.of() : Arrays.stream(text.split(","))
                    .map(item -> convert(item.strip(), elementType == Integer.class ? int.class : elementType))
                    .toList();
        }

        throw new IllegalArgumentException("the type " + type.getTypeName() + " is not supported");
    }

    private static Integer parseNumber(String text) {
        try {
            return Integer.valueOf(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("a whole number is expected");
        }
    }

    // Examples: 500ms, 30s, 5m, 2h
    private static Duration parseDuration(String text) {

        String unit = text.replaceAll("[0-9]", "").strip();
        int amount = parseNumber(text.replaceAll("[^0-9]", ""));

        return switch (unit) {
            case "ms" -> Duration.ofMillis(amount);
            case "s" -> Duration.ofSeconds(amount);
            case "m" -> Duration.ofMinutes(amount);
            case "h" -> Duration.ofHours(amount);
            default -> throw new IllegalArgumentException("a duration such as 30s or 5m is expected");
        };
    }

    // The constructor of a record has the same parameters as its components.
    private <T> T create(Class<T> type, RecordComponent[] components, Object[] values) {

        Class<?>[] parameters = Arrays.stream(components).map(RecordComponent::getType).toArray(Class<?>[]::new);

        try {
            var constructor = type.getDeclaredConstructor(parameters);
            constructor.setAccessible(true);
            return constructor.newInstance(values);
        } catch (InvocationTargetException e) {
            // The record itself has rejected the values.
            throw new IniException(type.getSimpleName() + ": " + e.getCause().getMessage());
        } catch (ReflectiveOperationException e) {
            throw new IniException("The type " + type.getSimpleName() + " cannot be created.");
        }
    }

    // maxConnections -> max-connections
    private static String toKey(String name) {
        return name.replaceAll("([a-z0-9])([A-Z])", "$1-$2").toLowerCase(Locale.ROOT);
    }
}
