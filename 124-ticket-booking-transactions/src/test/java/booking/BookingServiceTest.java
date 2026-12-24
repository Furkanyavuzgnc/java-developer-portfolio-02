// 124-BookingServiceTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the rules, the rollback and many simultaneous bookings.

package booking;

import booking.BookingService.Booking;
import booking.db.Database;
import booking.db.Transactions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Timeout(60)
class BookingServiceTest {

    private static final int BALANCE = 10_000;

    private Transactions transactions;
    private BookingService service;

    @BeforeEach
    void createDatabase() throws SQLException {
        transactions = new Transactions(Database.create(UUID.randomUUID().toString(), 2, 20, 10, BALANCE));
        service = new BookingService(transactions);
    }

    @Test
    void booksAndCancels() throws Exception {

        Booking booking = service.book(1, 1, List.of(12, 11, 12));
        assertEquals(List.of(11, 12), booking.seats());
        assertEquals(3000, booking.totalCents());
        assertEquals("..........XX........", service.seatPlan(1));
        assertEquals("....................", service.seatPlan(2));
        assertEquals(BALANCE - 3000, service.balance(1));
        assertEquals(List.of(booking), service.bookings(1));

        assertEquals(3000, service.cancel(1, booking.id()));
        assertEquals("....................", service.seatPlan(1));
        assertEquals(BALANCE, service.balance(1));
        assertThrows(BookingException.class, () -> service.cancel(1, booking.id()));
    }

    @Test
    void refusesTakenAndMissingSeats() throws Exception {
        service.book(1, 1, List.of(5));
        assertThrows(BookingException.class, () -> service.book(2, 1, List.of(4, 5)));
        assertThrows(BookingException.class, () -> service.book(2, 1, List.of(4, 99)));
        assertThrows(BookingException.class, () -> service.book(2, 1, List.of()));
        assertThrows(BookingException.class, () -> service.book(99, 1, List.of(4)));

        // Seat 4 must not be reserved by the failed attempts.
        assertEquals("....X...............", service.seatPlan(1));
        assertEquals(BALANCE, service.balance(2));
    }

    @Test
    void nobodyCanSpendMoreThanTheBalance() throws Exception {
        service.book(1, 1, List.of(1, 2, 3, 4));
        assertThrows(BookingException.class, () -> service.book(1, 1, List.of(20)));
        assertEquals(0, service.balance(1));
    }

    @Test
    void onlyTheOwnerCanCancel() throws Exception {
        Booking booking = service.book(1, 1, List.of(1));
        assertThrows(BookingException.class, () -> service.cancel(2, booking.id()));
    }

    @Test
    void anErrorUndoesEverything() throws Exception {

        assertThrows(IllegalStateException.class, () -> transactions.run(connection -> {
            try (var statement = connection.createStatement()) {
                statement.executeUpdate("UPDATE customer SET balance_cents = 0");
            }
            throw new IllegalStateException("The computer explodes.");
        }));

        assertEquals(BALANCE, service.balance(1));
    }

    @Test
    void aSeatIsSoldOnlyOnce() throws Exception {

        AtomicInteger successful = new AtomicInteger();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 200; i++) {
                int customer = 1 + i % 10;
                executor.submit(() -> {
                    service.book(customer, 1, List.of(7));
                    return successful.incrementAndGet();
                });
            }
        }

        assertEquals(1, successful.get());
    }

    // Money and seats must always fit together, whatever happens.
    @Test
    void moneyAndSeatsAreAlwaysConsistent() throws Exception {

        AtomicInteger databaseErrors = new AtomicInteger();

        try (ExecutorService executor = Executors.newFixedThreadPool(16)) {
            for (int i = 0; i < 16; i++) {
                int number = i;
                executor.submit(() -> {
                    for (int k = 0; k < 100; k++) {
                        try {
                            int customer = 1 + (number + k) % 10;
                            Booking booking = service.book(customer, 1 + k % 2,
                                    List.of(1 + (number * 7 + k) % 20, 1 + (number + k * 3) % 20));
                            if (k % 4 != 0) {
                                service.cancel(customer, booking.id());
                            }
                        } catch (BookingException e) {
                            // Normal: the seat is taken or the money is spent.
                        } catch (SQLException e) {
                            databaseErrors.incrementAndGet();
                        }
                    }
                });
            }
        }

        assertEquals(0, databaseErrors.get());
        int spent = 0;
        int seats = 0;

        for (int customer = 1; customer <= 10; customer++) {
            List<Booking> bookings = service.bookings(customer);
            int total = bookings.stream().mapToInt(Booking::totalCents).sum();
            assertEquals(BALANCE - total, service.balance(customer));
            spent += total;
            seats += bookings.stream().mapToInt(booking -> booking.seats().size()).sum();
        }

        String plan = service.seatPlan(1) + service.seatPlan(2);
        assertEquals(seats, plan.chars().filter(seat -> seat == 'X').count());

        int value = 0;
        for (int i = 0; i < plan.length(); i++) {
            value += plan.charAt(i) == 'X' ? (i % 20 < 10 ? 2500 : 1500) : 0;
        }
        assertEquals(spent, value);
    }
}
