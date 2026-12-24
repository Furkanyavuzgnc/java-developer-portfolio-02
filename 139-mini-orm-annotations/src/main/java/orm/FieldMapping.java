// 139-FieldMapping.java
// Author: Furkan Yavuz Genç
// Description: Connects a field of a class with a column of a table.

package orm;

import java.lang.invoke.MethodType;
import java.lang.reflect.Field;

// type is null for references to other entities.
record FieldMapping(Field field, String column, ColumnType type, boolean required, boolean unique) {

    boolean isReference() {
        return type == null;
    }

    Object get(Object entity) {
        try {
            return field.get(entity);
        } catch (IllegalAccessException e) {
            throw new OrmException("The field " + field + " cannot be read.", e);
        }
    }

    void set(Object entity, Object value) {
        try {
            // A primitive field cannot be null, so it keeps its default value.
            if (value != null || !field.getType().isPrimitive()) {
                field.set(entity, value);
            }
        } catch (IllegalAccessException e) {
            throw new OrmException("The field " + field + " cannot be changed.", e);
        }
    }

    // Can this value be compared with the field? For a primitive type, the
    // class of the values is another one: int -> Integer.
    boolean accepts(Object value) {
        return MethodType.methodType(field.getType()).wrap().returnType().isInstance(value);
    }

    // The value for the database. References are stored as the id of the target.
    Object databaseValue(Object value) {
        if (value == null) {
            return null;
        }
        return isReference() ? EntityMapping.of(value.getClass()).id().get(value) : type.toDatabase().apply(value);
    }
}
