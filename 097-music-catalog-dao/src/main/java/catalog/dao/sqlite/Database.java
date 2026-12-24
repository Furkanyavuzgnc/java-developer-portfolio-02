// 097-Database.java
// Author: Furkan Yavuz Genç
// Description: Opens the connection, creates the tables and runs statements.
// The DAOs share this code.

package catalog.dao.sqlite;

import catalog.dao.DaoException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class Database implements AutoCloseable {

    // Converts one row to an object.
    @FunctionalInterface
    interface RowMapper<T> {
        T map(ResultSet row) throws SQLException;
    }

    @FunctionalInterface
    interface Work<T> {
        T run() throws SQLException;
    }

    private final Connection connection;

    public Database(String url) {

        try {
            connection = DriverManager.getConnection(url);

            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");

                // The script contains no semicolons inside of texts.
                for (String command : readSchema().split(";")) {
                    if (!command.isBlank()) {
                        statement.execute(command);
                    }
                }
            }
        } catch (SQLException e) {
            throw new DaoException("The database could not be opened.", e);
        }
    }

    private static String readSchema() {
        try (InputStream input = Database.class.getResourceAsStream("/schema.sql")) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DaoException("The file schema.sql could not be read.", e);
        }
    }

    <T> List<T> query(String sql, RowMapper<T> mapper, Object... parameters) {

        try (PreparedStatement statement = prepare(sql, parameters);
             ResultSet row = statement.executeQuery()) {

            List<T> result = new ArrayList<>();

            while (row.next()) {
                result.add(mapper.map(row));
            }

            return result;
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    // Returns the number of changed rows.
    int update(String sql, Object... parameters) {
        try (PreparedStatement statement = prepare(sql, parameters)) {
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    // Returns the id of the new row.
    long insert(String sql, Object... parameters) {
        try (PreparedStatement statement = prepare(sql, parameters)) {
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    // Send many similar rows at once.
    void batch(String sql, List<Object[]> rows) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Object[] row : rows) {
                bind(statement, row);
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    // Everything inside of the work is saved together or not at all.
    <T> T inTransaction(Work<T> work) {

        try {
            connection.setAutoCommit(false);

            try {
                T result = work.run();
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    private PreparedStatement prepare(String sql, Object... parameters) throws SQLException {

        PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);

        try {
            bind(statement, parameters);
            return statement;
        } catch (SQLException e) {
            statement.close();
            throw e;
        }
    }

    private static void bind(PreparedStatement statement, Object... parameters) throws SQLException {
        for (int i = 0; i < parameters.length; i++) {
            statement.setObject(i + 1, parameters[i]);
        }
    }

    // The rules of the tables become understandable messages.
    private static DaoException translate(SQLException e) {

        String details = String.valueOf(e.getMessage());

        String message = details.contains("UNIQUE") ? "This entry already exists."
                : details.contains("FOREIGN KEY") ? "The related entry does not exist."
                : details.contains("CHECK") ? "A value is not allowed."
                : "The database reported an error: " + details;

        return new DaoException(message, e);
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw translate(e);
        }
    }
}
