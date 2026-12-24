// 105-Condition.java
// Author: Furkan Yavuz Genç
// Description: A condition for WHERE, HAVING and JOIN. Conditions can be
// combined like a tree.

package sql;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

public final class Condition {

    // The empty condition. It disappears when it is combined with others,
    // which makes optional search filters very easy.
    private static final Condition NONE = new Condition("", List.of());

    private final String sql;
    private final List<Object> parameters;

    private Condition(String sql, List<Object> parameters) {
        this.sql = sql;
        this.parameters = parameters;
    }

    // A HAVING condition can also use functions, for example COUNT(*).
    private static Condition compare(String column, String operator, Object value) {

        // In SQL "x = NULL" is never true, which is a very common mistake.
        if (value == null) {
            throw new IllegalArgumentException("Use isNull or isNotNull for the column " + column + ".");
        }

        List<Object> parameters = new ArrayList<>();
        String right = operand(value, parameters);
        return new Condition(Identifier.selected(column) + " " + operator + " " + right, parameters);
    }

    // The right side is a parameter or a complete query in parentheses.
    private static String operand(Object value, List<Object> parameters) {

        if (value instanceof Select select) {
            Query query = select.build();
            parameters.addAll(query.parameters());
            return "(" + query.sql() + ")";
        }

        parameters.add(value);
        return "?";
    }

    public static Condition none() {
        return NONE;
    }

    public static Condition eq(String column, Object value) {
        return compare(column, "=", value);
    }

    public static Condition ne(String column, Object value) {
        return compare(column, "<>", value);
    }

    public static Condition lt(String column, Object value) {
        return compare(column, "<", value);
    }

    public static Condition le(String column, Object value) {
        return compare(column, "<=", value);
    }

    public static Condition gt(String column, Object value) {
        return compare(column, ">", value);
    }

    public static Condition ge(String column, Object value) {
        return compare(column, ">=", value);
    }

    public static Condition isNull(String column) {
        return new Condition(Identifier.column(column) + " IS NULL", List.of());
    }

    public static Condition isNotNull(String column) {
        return new Condition(Identifier.column(column) + " IS NOT NULL", List.of());
    }

    // Compare two columns, mostly for joins.
    public static Condition columns(String left, String right) {
        return new Condition(Identifier.column(left) + " = " + Identifier.column(right), List.of());
    }

    // The text may contain % and _. They are searched as normal characters.
    public static Condition contains(String column, String text) {
        String escaped = text.replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return new Condition(Identifier.column(column) + " LIKE ? ESCAPE '!'", List.of("%" + escaped + "%"));
    }

    public static Condition in(String column, Collection<?> values) {

        // "IN ()" is a syntax error. Nothing can be in an empty list, so the
        // condition is always false.
        if (values.isEmpty()) {
            return new Condition("1 = 0", List.of());
        }

        String marks = values.stream().map(_ -> "?").collect(Collectors.joining(", "));
        return new Condition(Identifier.column(column) + " IN (" + marks + ")", new ArrayList<>(values));
    }

    public static Condition in(String column, Select query) {
        Query built = query.build();
        return new Condition(Identifier.column(column) + " IN (" + built.sql() + ")", built.parameters());
    }

    public static Condition and(Condition... conditions) {
        return join(" AND ", conditions);
    }

    public static Condition or(Condition... conditions) {
        return join(" OR ", conditions);
    }

    public static Condition not(Condition condition) {

        if (condition.isEmpty()) {
            throw new IllegalArgumentException("An empty condition cannot be negated.");
        }

        return new Condition("NOT (" + condition.sql + ")", condition.parameters);
    }

    // Parentheses around each combination keep the meaning of nested
    // conditions, because AND binds stronger than OR.
    private static Condition join(String operator, Condition... conditions) {

        List<Condition> used = Arrays.stream(conditions).filter(condition -> !condition.isEmpty()).toList();

        if (used.isEmpty()) {
            return NONE;
        }
        if (used.size() == 1) {
            return used.getFirst();
        }

        List<Object> parameters = new ArrayList<>();
        used.forEach(condition -> parameters.addAll(condition.parameters));

        return new Condition(used.stream().map(condition -> condition.sql)
                .collect(Collectors.joining(operator, "(", ")")), parameters);
    }

    boolean isEmpty() {
        return sql.isEmpty();
    }

    String sql() {
        return sql;
    }

    List<Object> parameters() {
        return parameters;
    }
}
