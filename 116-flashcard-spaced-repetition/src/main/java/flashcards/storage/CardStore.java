// 116-CardStore.java
// Author: Furkan Yavuz Genç
// Description: Saves all cards in a SQLite database.

package flashcards.storage;

import flashcards.model.Card;
import flashcards.model.DeckInfo;
import flashcards.model.Schedule;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class CardStore implements AutoCloseable {

    private final Connection connection;

    public CardStore(Path file) throws SQLException {

        connection = DriverManager.getConnection("jdbc:sqlite:" + file);

        try (Statement statement = connection.createStatement()) {
            // Dates are stored as 2026-01-31, so they can be compared as text.
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS card (
                        id INTEGER PRIMARY KEY,
                        deck TEXT NOT NULL,
                        front TEXT NOT NULL,
                        back TEXT NOT NULL,
                        repetitions INTEGER NOT NULL,
                        ease REAL NOT NULL,
                        interval_days INTEGER NOT NULL,
                        due TEXT NOT NULL)""");
            statement.execute("CREATE INDEX IF NOT EXISTS card_due ON card (deck, due)");
        }
    }

    public Card add(String deck, String front, String back, LocalDate today) throws SQLException {

        Schedule schedule = Schedule.newCard(today);

        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO card (deck, front, back, repetitions, ease, interval_days, due) VALUES (?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, deck);
            statement.setString(2, front);
            statement.setString(3, back);
            statement.setInt(4, schedule.repetitions());
            statement.setDouble(5, schedule.ease());
            statement.setInt(6, schedule.intervalDays());
            statement.setString(7, schedule.due().toString());
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return new Card(keys.getLong(1), deck, front, back, schedule);
            }
        }
    }

    public void saveSchedule(Card card) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE card SET repetitions = ?, ease = ?, interval_days = ?, due = ? WHERE id = ?")) {
            statement.setInt(1, card.schedule().repetitions());
            statement.setDouble(2, card.schedule().ease());
            statement.setInt(3, card.schedule().intervalDays());
            statement.setString(4, card.schedule().due().toString());
            statement.setLong(5, card.id());
            statement.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM card WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        }
    }

    public List<DeckInfo> decks(LocalDate today) throws SQLException {

        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT deck, COUNT(*), SUM(due <= ?) FROM card GROUP BY deck ORDER BY deck")) {

            statement.setString(1, today.toString());
            List<DeckInfo> decks = new ArrayList<>();

            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    decks.add(new DeckInfo(row.getString(1), row.getInt(2), row.getInt(3)));
                }
            }

            return decks;
        }
    }

    public List<Card> cards(String deck) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT * FROM card WHERE deck = ? ORDER BY id")) {
            statement.setString(1, deck);
            return read(statement);
        }
    }

    // Cards that waited longest come first.
    public List<Card> dueCards(String deck, LocalDate today) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT * FROM card WHERE deck = ? AND due <= ? ORDER BY due, id")) {
            statement.setString(1, deck);
            statement.setString(2, today.toString());
            return read(statement);
        }
    }

    private static List<Card> read(PreparedStatement statement) throws SQLException {

        List<Card> cards = new ArrayList<>();

        try (ResultSet row = statement.executeQuery()) {
            while (row.next()) {
                cards.add(new Card(row.getLong("id"), row.getString("deck"), row.getString("front"),
                        row.getString("back"), new Schedule(row.getInt("repetitions"), row.getDouble("ease"),
                        row.getInt("interval_days"), LocalDate.parse(row.getString("due")))));
            }
        }

        return cards;
    }

    // A few cards, so that the program can be tried immediately.
    public void addExamples(LocalDate today) throws SQLException {
        String[][] examples = {
                {"Java", "Which keyword prevents a class from being extended?", "final"},
                {"Java", "What does the JVM do with objects that are no longer reachable?",
                        "The garbage collector frees their memory."},
                {"Java", "Which interface allows an object in a try-with-resources block?", "AutoCloseable"},
                {"Java", "What is the difference between == and equals?",
                        "== compares references, equals compares the content."},
                {"Capitals", "Japan", "Tokyo"},
                {"Capitals", "Canada", "Ottawa"},
                {"Capitals", "Australia", "Canberra"}};

        for (String[] example : examples) {
            add(example[0], example[1], example[2], today);
        }
    }

    @Override
    public void close() throws SQLException {
        connection.close();
    }
}
