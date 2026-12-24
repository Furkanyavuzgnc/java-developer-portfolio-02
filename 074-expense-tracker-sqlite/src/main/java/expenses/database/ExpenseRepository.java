// 074-ExpenseRepository.java
// Author: Furkan Yavuz Genç
// Description: All SQL statements of the application. Every value from the
// user is sent as a parameter, never as part of the SQL text.

package expenses.database;

import expenses.model.CategorySummary;
import expenses.model.Expense;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ExpenseRepository {

    private final Connection connection;

    public ExpenseRepository(Connection connection) {
        this.connection = connection;
    }

    public int add(LocalDate date, String category, String note, long cents) throws SQLException {

        // Both statements belong together, so they run in one transaction.
        connection.setAutoCommit(false);

        try {
            ensureCategory(category);

            String sql = """
                    INSERT INTO expense (category_id, spent_on, note, cents)
                    SELECT id, ?, ?, ? FROM category WHERE name = ?""";

            try (PreparedStatement statement =
                         connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, date.toString());
                statement.setString(2, note);
                statement.setLong(3, cents);
                statement.setString(4, category);
                statement.executeUpdate();

                try (ResultSet keys = statement.getGeneratedKeys()) {
                    keys.next();
                    int id = keys.getInt(1);
                    connection.commit();
                    return id;
                }
            }
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    private void ensureCategory(String name) throws SQLException {

        String sql = "INSERT INTO category (name) VALUES (?) ON CONFLICT(name) DO NOTHING";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.executeUpdate();
        }
    }

    public boolean delete(int id) throws SQLException {

        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM expense WHERE id = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    public void setBudget(String category, long cents) throws SQLException {

        // An "upsert": insert a new category or update the existing one.
        String sql = """
                INSERT INTO category (name, budget_cents) VALUES (?, ?)
                ON CONFLICT(name) DO UPDATE SET budget_cents = excluded.budget_cents""";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, category);
            statement.setLong(2, cents);
            statement.executeUpdate();
        }
    }

    // Search in notes and category names. An empty text returns everything.
    public List<Expense> search(String text, int limit) throws SQLException {

        String sql = """
                SELECT e.id, e.spent_on, c.name, e.note, e.cents
                FROM expense e JOIN category c ON c.id = e.category_id
                WHERE e.note LIKE ? ESCAPE '!' OR c.name LIKE ? ESCAPE '!'
                ORDER BY e.spent_on DESC, e.id DESC
                LIMIT ?""";

        // % and _ are wildcards in LIKE, so they are escaped in user input.
        String pattern = "%" + text.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, pattern);
            statement.setString(2, pattern);
            statement.setInt(3, limit);

            List<Expense> expenses = new ArrayList<>();

            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    expenses.add(new Expense(row.getInt("id"), LocalDate.parse(row.getString("spent_on")),
                            row.getString("name"), row.getString("note"), row.getLong("cents")));
                }
            }

            return expenses;
        }
    }

    // The database groups and adds the expenses. A LEFT JOIN also returns
    // categories that have a budget but no expenses in this month.
    public List<CategorySummary> monthlyReport(YearMonth month) throws SQLException {

        String sql = """
                SELECT c.name, c.budget_cents, COUNT(e.id) AS amount, COALESCE(SUM(e.cents), 0) AS total
                FROM category c
                LEFT JOIN expense e ON e.category_id = c.id AND e.spent_on BETWEEN ? AND ?
                GROUP BY c.id
                HAVING amount > 0 OR c.budget_cents IS NOT NULL
                ORDER BY total DESC, c.name""";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, month.atDay(1).toString());
            statement.setString(2, month.atEndOfMonth().toString());

            List<CategorySummary> summaries = new ArrayList<>();

            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {

                    // getLong returns 0 for NULL, so wasNull must be checked.
                    long budget = row.getLong("budget_cents");
                    Long budgetOrNull = row.wasNull() ? null : budget;

                    summaries.add(new CategorySummary(row.getString("name"), row.getInt("amount"),
                            row.getLong("total"), budgetOrNull));
                }
            }

            return summaries;
        }
    }

    // The total of each month of a year. Months without expenses are missing.
    public Map<Integer, Long> yearlyTotals(int year) throws SQLException {

        String sql = """
                SELECT CAST(substr(spent_on, 6, 2) AS INTEGER) AS month, SUM(cents) AS total
                FROM expense
                WHERE substr(spent_on, 1, 4) = ?
                GROUP BY month
                ORDER BY month""";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, String.format("%04d", year));
            Map<Integer, Long> totals = new LinkedHashMap<>();

            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    totals.put(row.getInt("month"), row.getLong("total"));
                }
            }

            return totals;
        }
    }
}
