// 105-Query.java
// Author: Furkan Yavuz Genç
// Description: The finished SQL text and its parameters. Values are never
// part of the text.

package sql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public record Query(String sql, List<Object> parameters) {

    public Query {
        // List.copyOf does not allow null, but NULL is a normal SQL value.
        parameters = Collections.unmodifiableList(new ArrayList<>(parameters));
    }

    // The caller must close the statement.
    public PreparedStatement prepare(Connection connection) throws SQLException {

        PreparedStatement statement = connection.prepareStatement(sql);

        try {
            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }
            return statement;
        } catch (SQLException e) {
            statement.close();
            throw e;
        }
    }
}
