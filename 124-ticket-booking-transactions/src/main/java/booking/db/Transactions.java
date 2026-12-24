// 124-Transactions.java
// Author: Furkan Yavuz Genç
// Description: Runs work inside of a transaction: everything or nothing.

package booking.db;

import booking.BookingException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.ThreadLocalRandom;

public final class Transactions {

    @FunctionalInterface
    public interface Work<T> {
        T run(Connection connection) throws SQLException, BookingException;
    }

    private static final int MAX_ATTEMPTS = 10;

    private final DataSource dataSource;

    public Transactions(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public <T> T run(Work<T> work) throws SQLException, BookingException {

        for (int attempt = 1; ; attempt++) {
            try {
                return runOnce(work);
            } catch (SQLException e) {
                if (!canBeRepeated(e) || attempt == MAX_ATTEMPTS) {
                    throw e;
                }
                pause(attempt);
            }
        }
    }

    private <T> T runOnce(Work<T> work) throws SQLException, BookingException {

        try (Connection connection = dataSource.getConnection()) {

            connection.setAutoCommit(false);

            try {
                T result = work.run(connection);
                connection.commit();
                return result;
            } catch (Throwable e) {
                // An error during the rollback must not hide the real problem.
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            }
        }
    }

    // Class 40 means: deadlock or a conflict between transactions. The database
    // has already undone the work, so it is safe to try it again. HYT00 is a
    // lock that was not free in time.
    private static boolean canBeRepeated(SQLException error) {
        String state = error.getSQLState();
        return state != null && (state.startsWith("40") || state.equals("HYT00"));
    }

    // A random pause prevents both transactions from colliding again.
    private static void pause(int attempt) throws SQLException {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextLong(5L * attempt) + 1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("Interrupted while waiting for the next attempt.", e);
        }
    }
}
