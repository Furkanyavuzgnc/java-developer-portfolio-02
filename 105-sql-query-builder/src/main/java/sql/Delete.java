// 105-Delete.java
// Author: Furkan Yavuz Genç
// Description: Builds DELETE statements. Deleting all rows must be requested
// explicitly.

package sql;

import java.util.ArrayList;
import java.util.List;

public final class Delete {

    private final String table;
    private Condition where = Condition.none();
    private boolean allRows;

    Delete(String table) {
        this.table = Identifier.table(table);
    }

    public Delete where(Condition condition) {
        where = Condition.and(where, condition);
        return this;
    }

    public Delete allRows() {
        allRows = true;
        return this;
    }

    public Query build() {

        if (where.isEmpty() && !allRows) {
            throw new IllegalStateException("Without where() all rows would be deleted. Call allRows() if you want this.");
        }

        StringBuilder sql = new StringBuilder("DELETE FROM " + table);
        List<Object> parameters = new ArrayList<>();
        Select.append(sql, " WHERE ", where, parameters);
        return new Query(sql.toString(), parameters);
    }
}
