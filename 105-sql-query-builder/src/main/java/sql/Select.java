// 105-Select.java
// Author: Furkan Yavuz Genç
// Description: Builds SELECT statements. The methods can be called in any
// order.

package sql;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class Select {

    private final List<String> columns;
    private final List<String> joins = new ArrayList<>();
    private final List<Object> joinParameters = new ArrayList<>();
    private final List<String> groups = new ArrayList<>();
    private final List<String> orders = new ArrayList<>();

    private String table;
    private boolean distinct;
    private Condition where = Condition.none();
    private Condition having = Condition.none();
    private Integer limit;
    private Integer offset;

    Select(String... columns) {
        this.columns = columns.length == 0 ? List.of("*")
                : Stream.of(columns).map(Identifier::selected).toList();
    }

    public Select from(String name) {
        table = Identifier.table(name);
        return this;
    }

    public Select distinct() {
        distinct = true;
        return this;
    }

    public Select join(String name, Condition on) {
        return addJoin("JOIN ", name, on);
    }

    public Select leftJoin(String name, Condition on) {
        return addJoin("LEFT JOIN ", name, on);
    }

    private Select addJoin(String kind, String name, Condition on) {

        // A join without a condition combines every row with every other row.
        if (on.isEmpty()) {
            throw new IllegalArgumentException("The join of " + name + " needs a condition.");
        }

        joins.add(kind + Identifier.table(name) + " ON " + on.sql());
        joinParameters.addAll(on.parameters());
        return this;
    }

    // Several calls are combined with AND.
    public Select where(Condition condition) {
        where = Condition.and(where, condition);
        return this;
    }

    public Select groupBy(String... names) {
        Stream.of(names).map(Identifier::column).forEach(groups::add);
        return this;
    }

    public Select having(Condition condition) {
        having = Condition.and(having, condition);
        return this;
    }

    public Select orderBy(String column) {
        orders.add(Identifier.column(column));
        return this;
    }

    public Select orderByDesc(String column) {
        orders.add(Identifier.column(column) + " DESC");
        return this;
    }

    public Select limit(int rows) {
        limit = requirePositive(rows);
        return this;
    }

    // Page numbers start with 1.
    public Select page(int number, int size) {
        offset = Math.multiplyExact(requirePositive(number) - 1, requirePositive(size));
        limit = size;
        return this;
    }

    private static int requirePositive(int number) {
        if (number < 1) {
            throw new IllegalArgumentException("The number must be positive: " + number);
        }
        return number;
    }

    // The order of the parameters must match the question marks in the text.
    public Query build() {

        if (table == null) {
            throw new IllegalStateException("from() is missing.");
        }
        if (!having.isEmpty() && groups.isEmpty()) {
            throw new IllegalStateException("having() needs groupBy().");
        }

        List<Object> parameters = new ArrayList<>(joinParameters);
        StringBuilder sql = new StringBuilder(distinct ? "SELECT DISTINCT " : "SELECT ")
                .append(String.join(", ", columns)).append(" FROM ").append(table);

        joins.forEach(join -> sql.append(' ').append(join));
        append(sql, " WHERE ", where, parameters);

        if (!groups.isEmpty()) {
            sql.append(groups.stream().collect(Collectors.joining(", ", " GROUP BY ", "")));
        }

        append(sql, " HAVING ", having, parameters);

        if (!orders.isEmpty()) {
            sql.append(orders.stream().collect(Collectors.joining(", ", " ORDER BY ", "")));
        }
        if (limit != null) {
            sql.append(" LIMIT ?");
            parameters.add(limit);
        }
        if (offset != null && offset > 0) {
            sql.append(" OFFSET ?");
            parameters.add(offset);
        }

        return new Query(sql.toString(), parameters);
    }

    static void append(StringBuilder sql, String keyword, Condition condition, List<Object> parameters) {
        if (!condition.isEmpty()) {
            sql.append(keyword).append(condition.sql());
            parameters.addAll(condition.parameters());
        }
    }
}
