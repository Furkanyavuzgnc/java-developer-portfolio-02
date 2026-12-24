// 139-LibraryApp.java
// Author: Furkan Yavuz Genç
// Description: Stores a small library and prints the created SQL.

package library;

import orm.OrmException;
import orm.Query.Operator;
import orm.Session;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

public class LibraryApp {

    public static void main(String[] args) throws IOException {

        System.out.println("===== MINI ORM =====");

        Path file = Files.createTempFile("library", ".db");
        String url = "jdbc:sqlite:" + file;

        try {
            fill(url);
            change(url);
            showError(url);
        } finally {
            Files.deleteIfExists(file);
        }
    }

    private static Session open(String url) {
        return Session.open(url, sql -> System.out.println("    SQL: " + sql));
    }

    private static void fill(String url) {

        System.out.println("\nCreating tables and storing objects:");

        try (Session session = open(url)) {
            session.createTables(Author.class, Book.class);
            Author carroll = new Author("Lewis Carroll");
            Author verne = new Author("Jules Verne");
            session.add(new Book("Alice in Wonderland", carroll, LocalDate.of(1865, 11, 26), new BigDecimal("9.90")));
            session.add(new Book("Around the World in 80 Days", verne, LocalDate.of(1873, 1, 30),
                    new BigDecimal("12.50")));
            session.add(new Book("The Mysterious Island", verne, LocalDate.of(1875, 1, 1), new BigDecimal("14.00")));
            session.add(carroll);
            session.add(verne);
            session.commit();
        }
    }

    private static void change(String url) {

        System.out.println("\nBooks since 1870, all authors are loaded with one query:");

        try (Session session = open(url)) {

            session.query(Book.class).where("publishedOn", Operator.AT_LEAST, LocalDate.of(1870, 1, 1))
                    .orderBy("title").list().forEach(book -> System.out.println("  " + book));

            System.out.println("\nBorrowing a book, only one column is written:");
            session.query(Book.class).where("title", Operator.CONTAINS, "alice").first().orElseThrow().borrow();
            session.commit();
            System.out.println("  Borrowed books: "
                    + session.query(Book.class).where("state", Book.State.BORROWED).count());
        }
    }

    private static void showError(String url) {

        System.out.println("\nStoring the same author twice:");

        try (Session session = open(url)) {
            session.add(new Author("Jules Verne"));
            session.commit();
        } catch (OrmException e) {
            System.out.println("  Error: " + e.getMessage());
        }
    }
}
