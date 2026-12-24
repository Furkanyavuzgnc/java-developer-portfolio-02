// 124-BookingService.java
// Author: Furkan Yavuz Genç
// Description: Books and cancels seats. Paying and reserving happen together
// or not at all.

package booking;

import booking.db.Transactions;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

public final class BookingService {

    public record Booking(int id, int showId, List<Integer> seats, int totalCents) {
    }

    private static final int MAX_SEATS = 8;

    private final Transactions transactions;

    public BookingService(Transactions transactions) {
        this.transactions = transactions;
    }

    /*
     * "FOR UPDATE" locks the rows until the end of the transaction. Others who
     * want the same seats have to wait and then see that they are taken.
     *
     * All transactions lock in the same order: seats by number, then the
     * customer. Otherwise two of them could wait for each other forever.
     */
    public Booking book(int customerId, int showId, List<Integer> wantedSeats) throws SQLException, BookingException {

        // A TreeSet sorts the numbers and removes repeated ones.
        List<Integer> seats = List.copyOf(new TreeSet<>(wantedSeats));

        if (seats.isEmpty() || seats.size() > MAX_SEATS) {
            throw new BookingException("Please choose 1 to " + MAX_SEATS + " seats.");
        }

        return transactions.run(connection -> {

            int total = 0;

            for (int seat : seats) {
                total += lockSeat(connection, showId, seat);
            }

            requireFree(connection, showId, seats);
            pay(connection, customerId, total);
            int id = insertBooking(connection, customerId, total);
            insertSeats(connection, id, showId, seats);
            return new Booking(id, showId, seats, total);
        });
    }

    // Returns the price.
    private static int lockSeat(Connection connection, int showId, int seat) throws SQLException, BookingException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT price_cents FROM seat WHERE show_id = ? AND number = ? FOR UPDATE")) {
            statement.setInt(1, showId);
            statement.setInt(2, seat);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    throw new BookingException("Seat " + seat + " does not exist.");
                }
                return row.getInt(1);
            }
        }
    }

    private static void requireFree(Connection connection, int showId, List<Integer> seats)
            throws SQLException, BookingException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM booked_seat WHERE show_id = ? AND number = ?")) {
            for (int seat : seats) {
                statement.setInt(1, showId);
                statement.setInt(2, seat);
                try (ResultSet row = statement.executeQuery()) {
                    if (row.next()) {
                        throw new BookingException("Seat " + seat + " is already taken.");
                    }
                }
            }
        }
    }

    // Check and change in one statement. Reading the balance first and writing
    // it later would lose money when two payments happen at the same time.
    private static void pay(Connection connection, int customerId, int cents) throws SQLException, BookingException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE customer SET balance_cents = balance_cents - ? WHERE id = ? AND balance_cents >= ?")) {
            statement.setInt(1, cents);
            statement.setInt(2, customerId);
            statement.setInt(3, cents);
            if (statement.executeUpdate() == 0) {
                throw new BookingException("The customer does not exist or has not enough money.");
            }
        }
    }

    private static int insertBooking(Connection connection, int customerId, int total) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO booking (customer_id, total_cents) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, customerId);
            statement.setInt(2, total);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    private static void insertSeats(Connection connection, int id, int showId, List<Integer> seats)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("INSERT INTO booked_seat VALUES (?, ?, ?)")) {
            for (int seat : seats) {
                statement.setInt(1, id);
                statement.setInt(2, showId);
                statement.setInt(3, seat);
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    // Returns the refunded amount.
    public int cancel(int customerId, int bookingId) throws SQLException, BookingException {

        return transactions.run(connection -> {

            int total;

            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT total_cents FROM booking WHERE id = ? AND customer_id = ? FOR UPDATE")) {
                statement.setInt(1, bookingId);
                statement.setInt(2, customerId);
                try (ResultSet row = statement.executeQuery()) {
                    if (!row.next()) {
                        throw new BookingException("This customer has no booking with this number.");
                    }
                    total = row.getInt(1);
                }
            }

            // The seats are deleted automatically (ON DELETE CASCADE).
            update(connection, "DELETE FROM booking WHERE id = ?", bookingId);
            update(connection, "UPDATE customer SET balance_cents = balance_cents + ? WHERE id = ?",
                    total, customerId);
            return total;
        });
    }

    private static void update(Connection connection, String sql, int... values) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                statement.setInt(i + 1, values[i]);
            }
            statement.executeUpdate();
        }
    }

    // One character per seat: '.' is free and 'X' is taken.
    public String seatPlan(int showId) throws SQLException, BookingException {
        return transactions.run(connection -> {
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT booked.number IS NOT NULL
                    FROM seat LEFT JOIN booked_seat booked USING (show_id, number)
                    WHERE seat.show_id = ? ORDER BY seat.number""")) {
                statement.setInt(1, showId);
                StringBuilder plan = new StringBuilder();
                try (ResultSet row = statement.executeQuery()) {
                    while (row.next()) {
                        plan.append(row.getBoolean(1) ? 'X' : '.');
                    }
                }
                return plan.toString();
            }
        });
    }

    public List<Booking> bookings(int customerId) throws SQLException, BookingException {
        return transactions.run(connection -> {
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT booking.id, total_cents, show_id, number
                    FROM booking JOIN booked_seat ON booking_id = booking.id
                    WHERE customer_id = ? ORDER BY booking.id, number""")) {

                statement.setInt(1, customerId);
                List<Booking> result = new ArrayList<>();

                try (ResultSet row = statement.executeQuery()) {
                    while (row.next()) {
                        // Several rows belong to the same booking.
                        if (result.isEmpty() || result.getLast().id() != row.getInt(1)) {
                            result.add(new Booking(row.getInt(1), row.getInt(3), new ArrayList<>(), row.getInt(2)));
                        }
                        result.getLast().seats().add(row.getInt(4));
                    }
                }

                return result;
            }
        });
    }

    public int balance(int customerId) throws SQLException, BookingException {
        return transactions.run(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT balance_cents FROM customer WHERE id = ?")) {
                statement.setInt(1, customerId);
                try (ResultSet row = statement.executeQuery()) {
                    if (!row.next()) {
                        throw new BookingException("This customer does not exist.");
                    }
                    return row.getInt(1);
                }
            }
        });
    }
}
