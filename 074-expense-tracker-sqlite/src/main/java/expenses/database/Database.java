// 074-Database.java
// Author: Furkan Yavuz Genç
// Description: Opens the SQLite database file and creates the tables when
// the program starts for the first time.

package expenses.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database implements AutoCloseable {

    private final Connection connection;

    // Use "jdbc:sqlite:file.db" for a file or "jdbc:sqlite::memory:" for tests.
    public Database(String url) throws SQLException {

        connection = DriverManager.getConnection(url);

        try (Statement statement = connection.createStatement()) {

            // SQLite checks foreign keys only when this is switched on.
            statement.execute("PRAGMA foreign_keys = ON");

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS category (
                        id           INTEGER PRIMARY KEY,
                        name         TEXT NOT NULL UNIQUE COLLATE NOCASE,
                        budget_cents INTEGER CHECK (budget_cents > 0)
                    )""");

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS expense (
                        id          INTEGER PRIMARY KEY AUTOINCREMENT,
                        category_id INTEGER NOT NULL REFERENCES category(id),
                        spent_on    TEXT NOT NULL,
                        note        TEXT NOT NULL,
                        cents       INTEGER NOT NULL CHECK (cents > 0)
                    )""");

            // The index makes monthly reports fast, even with many expenses.
            statement.execute("CREATE INDEX IF NOT EXISTS idx_expense_date ON expense(spent_on)");
        }
    }

    public Connection connection() {
        return connection;
    }

    @Override
    public void close() throws SQLException {
        connection.close();
    }
}
