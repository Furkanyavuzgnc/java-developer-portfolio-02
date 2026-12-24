// 105-Update.java
// Author: Furkan Yavuz Genç
// Description: Builds UPDATE statements. Changing all rows must be requested
// explicitly.

package sql;

import java.util.ArrayList;
import java.util.List;

public final class Update {

    private final String table;
    private final List<String> assignments = new ArrayList<>();
    private final List<Object> parameters = new ArrayList<>();
    private Condition where = Condition.none();
    private boolean allRows;

    Update(String table) {
        this.table = Identifier.table(table);
    }

    public Update set(String column, Object value) {
        assignments.add(Identifier.column(column) + " = ?");
        parameters.add(value);
        return this;
    }

    public Update where(Condition condition) {
        where = Condition.and(where, condition);
        return this;
    }

    public Update allRows() {
        allRows = true;
        return this;
    }

    public Query build() {

        if (assignments.isEmpty()) {
            throw new IllegalStateException("set() is missing.");
        }
        if (where.isEmpty() && !allRows) {
            throw new IllegalStateException("Without where() all rows would change. Call allRows() if you want this.");
        }

        StringBuilder sql = new StringBuilder("UPDATE " + table + " SET " + String.join(", ", assignments));
        List<Object> all = new ArrayList<>(parameters);
        Select.append(sql, " WHERE ", where, all);
        return new Query(sql.toString(), all);
    }
}
