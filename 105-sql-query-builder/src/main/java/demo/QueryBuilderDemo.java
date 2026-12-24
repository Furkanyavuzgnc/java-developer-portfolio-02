// 105-QueryBuilderDemo.java
// Author: Furkan Yavuz Genç
// Description: Uses the library with an in-memory SQLite database and shows
// why text concatenation is dangerous.

package demo;

import sql.Condition;
import sql.Query;
import sql.Select;
import sql.Sql;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import static sql.Condition.and;
import static sql.Condition.columns;
import static sql.Condition.contains;
import static sql.Condition.eq;
import static sql.Condition.ge;
import static sql.Condition.gt;
import static sql.Condition.le;
import static sql.Condition.or;

public class QueryBuilderDemo {

    public static void main(String[] args) throws SQLException {

        System.out.println("===== SQL QUERY BUILDER =====");

        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {

            createTables(connection);

            show(connection, "Books that cost 10 to 20, or that are about Java", Sql.select("title", "price")
                    .from("book")
                    .where(or(and(ge("price", 10), le("price", 20)), contains("title", "java")))
                    .orderBy("title"));

            show(connection, "Authors with more than one book", Sql.select("a.name", "COUNT(*) AS books")
                    .from("author AS a")
                    .join("book AS b", columns("b.author_id", "a.id"))
                    .groupBy("a.name")
                    .having(gt("COUNT(*)", 1))
                    .orderByDesc("books"));

            show(connection, "Books above the average price", Sql.select("title")
                    .from("book")
                    .where(gt("price", Sql.select("AVG(price)").from("book"))));

            System.out.println("\nOptional filters (only the used ones appear in the SQL):");
            System.out.println("  " + search("java", null).build().sql());
            System.out.println("  " + search("java", 30).build().sql());
            System.out.println("  " + search(null, null).build().sql());

            showInjection(connection);
        }
    }

    // A typical search form: empty fields should not be part of the query.
    private static Select search(String title, Integer maxPrice) {
        return Sql.select().from("book")
                .where(title == null ? Condition.none() : contains("title", title))
                .where(maxPrice == null ? Condition.none() : le("price", maxPrice));
    }

    private static void showInjection(Connection connection) throws SQLException {

        String input = "' OR '1' = '1";
        System.out.println("\nAn attacker searches for the title: " + input);

        try (Statement statement = connection.createStatement();
             ResultSet row = statement.executeQuery("SELECT COUNT(*) FROM book WHERE title = '" + input + "'")) {
            row.next();
            System.out.println("  Text concatenation returns " + row.getInt(1) + " books.");
        }

        Query safe = Sql.select("COUNT(*)").from("book").where(eq("title", input)).build();

        try (PreparedStatement statement = safe.prepare(connection); ResultSet row = statement.executeQuery()) {
            row.next();
            System.out.println("  The query builder returns " + row.getInt(1) + " books.");
        }

        try {
            Sql.select().from("book").orderBy("title; DROP TABLE book");
        } catch (IllegalArgumentException e) {
            System.out.println("  Dangerous names are rejected: " + e.getMessage());
        }
    }

    private static void show(Connection connection, String title, Select select) throws SQLException {

        Query query = select.build();
        System.out.println("\n" + title + ":\n  " + query.sql() + "\n  Parameters: " + query.parameters());

        try (PreparedStatement statement = query.prepare(connection); ResultSet row = statement.executeQuery()) {

            int count = row.getMetaData().getColumnCount();

            while (row.next()) {
                StringBuilder line = new StringBuilder("    ");
                for (int i = 1; i <= count; i++) {
                    line.append(i == 1 ? "" : " | ").append(row.getObject(i));
                }
                System.out.println(line);
            }
        }
    }

    private static void createTables(Connection connection) throws SQLException {

        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE author (id INTEGER PRIMARY KEY, name TEXT)");
            statement.execute("CREATE TABLE book (id INTEGER PRIMARY KEY, author_id INTEGER, title TEXT, price REAL)");
        }

        List<Query> inserts = List.of(
                Sql.insertInto("author").columns("id", "name")
                        .values(1, "A. Example").values(2, "B. Sample").build(),
                Sql.insertInto("book").columns("author_id", "title", "price")
                        .values(1, "Java in Small Steps", 35)
                        .values(1, "The Quiet Garden", 12.5)
                        .values(2, "Cooking for Two", 18)
                        .values(2, "Old Maps", 45)
                        .values(2, "Pocket Birds", 8).build());

        for (Query insert : inserts) {
            try (PreparedStatement statement = insert.prepare(connection)) {
                statement.executeUpdate();
            }
        }
    }
}
