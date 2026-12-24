// 139-ColumnType.java
// Author: Furkan Yavuz Genç
// Description: Converts Java values to values that SQLite can store, and
// back.

package orm;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

// toDatabase and toJava are never called with null.
record ColumnType(String sql, Function<Object, Object> toDatabase, Function<Object, Object> toJava) {

    private static final Map<Class<?>, ColumnType> TYPES = new HashMap<>();

    static {
        // SQLite returns small numbers as Integer and large ones as Long.
        register("integer", value -> value, value -> ((Number) value).intValue(), int.class, Integer.class);
        register("integer", value -> value, value -> ((Number) value).longValue(), long.class, Long.class);
        register("real", value -> value, value -> ((Number) value).doubleValue(), double.class, Double.class);
        register("integer", value -> (boolean) value ? 1 : 0, value -> ((Number) value).intValue() != 0,
                boolean.class, Boolean.class);
        register("text", value -> value, Object::toString, String.class);
        // As a text, no decimal place is lost.
        register("text", value -> ((BigDecimal) value).toPlainString(), value -> new BigDecimal(value.toString()),
                BigDecimal.class);
        // The ISO format 2026-03-05 is also sorted correctly as a text.
        register("text", Object::toString, value -> LocalDate.parse(value.toString()), LocalDate.class);
    }

    private static void register(String sql, Function<Object, Object> toDatabase, Function<Object, Object> toJava,
                                 Class<?>... types) {
        for (Class<?> type : types) {
            TYPES.put(type, new ColumnType(sql, toDatabase, toJava));
        }
    }

    // Returns null if the type is not supported.
    @SuppressWarnings({"unchecked", "rawtypes"})
    static ColumnType of(Class<?> type) {
        if (type.isEnum()) {
            // The name survives when somebody changes the order of the constants.
            return new ColumnType("text", value -> ((Enum<?>) value).name(),
                    value -> Enum.valueOf((Class<Enum>) type, value.toString()));
        }
        return TYPES.get(type);
    }
}
