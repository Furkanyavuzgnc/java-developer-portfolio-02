// 139-EntityMapping.java
// Author: Furkan Yavuz Genç
// Description: Everything that is known about an entity class. It is read
// once and then remembered.

package orm;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

final class EntityMapping {

    private static final Map<Class<?>, EntityMapping> CACHE = new ConcurrentHashMap<>();

    private final Class<?> type;
    private final String table;
    private final Constructor<?> constructor;
    private final List<FieldMapping> fields = new ArrayList<>();
    private FieldMapping id;

    static EntityMapping of(Class<?> type) {
        EntityMapping known = CACHE.get(type);
        if (known == null) {
            known = new EntityMapping(type);
            CACHE.put(type, known);
        }
        return known;
    }

    private EntityMapping(Class<?> type) {

        Entity entity = type.getAnnotation(Entity.class);

        if (entity == null) {
            throw new OrmException(type.getName() + " has no @Entity annotation.");
        }

        this.type = type;
        this.table = entity.table().isEmpty() ? snakeCase(type.getSimpleName()) : entity.table();

        try {
            constructor = type.getDeclaredConstructor();
            constructor.setAccessible(true);
        } catch (NoSuchMethodException e) {
            throw new OrmException(type.getName() + " needs a constructor without parameters.");
        }

        Set<String> names = new HashSet<>();

        for (Field field : type.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) && !Modifier.isTransient(field.getModifiers())) {
                FieldMapping mapping = map(field);
                if (!names.add(mapping.column().toLowerCase(Locale.ROOT))) {
                    throw new OrmException("The column " + mapping.column() + " exists twice in " + type.getName() + ".");
                }
                fields.add(mapping);
            }
        }

        if (id == null) {
            throw new OrmException(type.getName() + " needs a field with @Id.");
        }
    }

    private FieldMapping map(Field field) {

        field.setAccessible(true);
        Column column = field.getAnnotation(Column.class);
        boolean reference = field.getType().isAnnotationPresent(Entity.class);
        ColumnType columnType = reference ? null : ColumnType.of(field.getType());

        if (!reference && columnType == null) {
            throw new OrmException("The type of " + type.getSimpleName() + "." + field.getName()
                    + " is not supported. Mark it as transient if it should not be stored.");
        }

        String name = column == null || column.name().isEmpty()
                ? snakeCase(field.getName()) + (reference ? "_id" : "") : column.name();
        FieldMapping mapping = new FieldMapping(field, name, columnType,
                field.getType().isPrimitive() || column != null && column.required(),
                column != null && column.unique());

        if (field.isAnnotationPresent(Id.class)) {
            if (id != null || field.getType() != Long.class) {
                throw new OrmException(type.getName() + " needs exactly one @Id of the type Long.");
            }
            id = mapping;
        }

        return mapping;
    }

    // publishedOn -> published_on
    static String snakeCase(String name) {
        return name.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
    }

    // Quotes allow names such as "order", which are part of the SQL language.
    static String quote(String name) {
        return '"' + name.replace("\"", "\"\"") + '"';
    }

    Class<?> type() {
        return type;
    }

    FieldMapping id() {
        return id;
    }

    List<FieldMapping> fields() {
        return fields;
    }

    // Names from outside are only accepted if such a field exists. They can
    // therefore never contain SQL.
    FieldMapping field(String name) {
        return fields.stream().filter(mapping -> mapping.field().getName().equals(name)).findFirst()
                .orElseThrow(() -> new OrmException(type.getSimpleName() + " has no field '" + name + "'."));
    }

    String quotedTable() {
        return quote(table);
    }

    Object newInstance() {
        try {
            return constructor.newInstance();
        } catch (ReflectiveOperationException e) {
            throw new OrmException("No object of " + type.getName() + " could be created.", e);
        }
    }

    // ----- SQL that is always the same for a class -----

    String createSql() {
        return fields.stream().map(mapping -> {
            if (mapping == id) {
                return quote(mapping.column()) + " integer primary key autoincrement";
            }
            String definition = quote(mapping.column()) + " "
                    + (mapping.isReference() ? "integer" : mapping.type().sql())
                    + (mapping.required() ? " not null" : "") + (mapping.unique() ? " unique" : "");
            if (mapping.isReference()) {
                EntityMapping target = of(mapping.field().getType());
                definition += " references " + target.quotedTable() + "(" + quote(target.id.column()) + ")";
            }
            return definition;
        }).collect(Collectors.joining(", ", "create table if not exists " + quotedTable() + " (", ")"));
    }

    String insertSql() {
        List<FieldMapping> others = fields.stream().filter(mapping -> mapping != id).toList();
        if (others.isEmpty()) {
            return "insert into " + quotedTable() + " default values";
        }
        return "insert into " + quotedTable()
                + others.stream().map(mapping -> quote(mapping.column())).collect(Collectors.joining(", ", " (", ")"))
                + others.stream().map(_ -> "?").collect(Collectors.joining(", ", " values (", ")"));
    }

    String selectSql() {
        return "select " + fields.stream().map(mapping -> quote(mapping.column())).collect(Collectors.joining(", "))
                + " from " + quotedTable();
    }
}
