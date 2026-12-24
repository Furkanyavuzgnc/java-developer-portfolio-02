// 139-Query.java
// Author: Furkan Yavuz Genç
// Description: Searches for objects, with names of fields instead of SQL.

package orm;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class Query<T> {

    public enum Operator {
        EQUAL("="), NOT_EQUAL("<>"), LESS("<"), GREATER(">"), AT_MOST("<="), AT_LEAST(">="), CONTAINS("like");

        private final String sql;

        Operator(String sql) {
            this.sql = sql;
        }
    }

    private final Session session;
    private final EntityMapping mapping;
    private final Class<T> type;
    private final List<String> conditions = new ArrayList<>();
    private final List<Object> parameters = new ArrayList<>();
    private final List<String> order = new ArrayList<>();
    private int limit = -1;

    Query(Session session, EntityMapping mapping, Class<T> type) {
        this.session = session;
        this.mapping = mapping;
        this.type = type;
    }

    public Query<T> where(String field, Object value) {
        return where(field, Operator.EQUAL, value);
    }

    // Several conditions are connected with "and".
    public Query<T> where(String field, Operator operator, Object value) {

        FieldMapping target = mapping.field(field);
        String column = EntityMapping.quote(target.column());

        if (value == null) {
            // In SQL, "= null" is never true.
            conditions.add(column + switch (operator) {
                case EQUAL -> " is null";
                case NOT_EQUAL -> " is not null";
                default -> throw new OrmException("null can only be compared with EQUAL and NOT_EQUAL.");
            });
            return this;
        }

        if (operator == Operator.CONTAINS) {
            // % and _ have a special meaning, but here they are normal text.
            String text = value.toString().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
            conditions.add(column + " like ? escape '\\'");
            parameters.add("%" + text + "%");
            return this;
        }

        if (!target.accepts(value)) {
            throw new OrmException("The value '" + value + "' does not fit to the field '" + field + "'.");
        }
        // It is stored as a text, and as a text "9" is larger than "10".
        if (value instanceof BigDecimal && operator != Operator.EQUAL && operator != Operator.NOT_EQUAL) {
            throw new OrmException("BigDecimal values can only be compared with EQUAL and NOT_EQUAL.");
        }

        Object converted = target.databaseValue(value);

        if (converted == null) {
            throw new OrmException("The object for '" + field + "' is not stored yet.");
        }

        conditions.add(column + " " + operator.sql + " ?");
        parameters.add(converted);
        return this;
    }

    public Query<T> orderBy(String field) {
        order.add(EntityMapping.quote(mapping.field(field).column()));
        return this;
    }

    public Query<T> orderByDescending(String field) {
        order.add(EntityMapping.quote(mapping.field(field).column()) + " desc");
        return this;
    }

    public Query<T> limit(int count) {
        limit = count;
        return this;
    }

    public List<T> list() {
        session.flush();
        String rest = whereSql() + (order.isEmpty() ? "" : " order by " + String.join(", ", order))
                + (limit < 0 ? "" : " limit " + limit);
        return session.select(mapping, rest, parameters).stream().map(type::cast).toList();
    }

    public Optional<T> first() {
        return limit(1).list().stream().findFirst();
    }

    public long count() {
        session.flush();
        return session.count(mapping, whereSql(), parameters);
    }

    private String whereSql() {
        return conditions.isEmpty() ? "" : " where " + String.join(" and ", conditions);
    }
}
