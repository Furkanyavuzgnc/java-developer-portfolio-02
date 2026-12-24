// 105-Insert.java
// Author: Furkan Yavuz Genç
// Description: Builds INSERT statements with one or more rows.

package sql;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

public final class Insert {

    private final String table;
    private List<String> columns = List.of();
    private final List<Object> parameters = new ArrayList<>();
    private int rows;

    Insert(String table) {
        this.table = Identifier.table(table);
    }

    public Insert columns(String... names) {
        columns = Stream.of(names).map(Identifier::column).toList();
        return this;
    }

    public Insert values(Object... values) {

        if (values.length != columns.size() || values.length == 0) {
            throw new IllegalArgumentException("Expected " + columns.size() + " values but got "
                    + values.length + ".");
        }

        Collections.addAll(parameters, values);
        rows++;
        return this;
    }

    public Query build() {

        if (rows == 0) {
            throw new IllegalStateException("values() is missing.");
        }

        String row = "(" + String.join(", ", Collections.nCopies(columns.size(), "?")) + ")";

        return new Query("INSERT INTO " + table + " (" + String.join(", ", columns) + ") VALUES "
                + String.join(", ", Collections.nCopies(rows, row)), parameters);
    }
}
