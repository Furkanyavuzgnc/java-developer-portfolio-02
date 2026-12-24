// 124-RushDemo.java
// Author: Furkan Yavuz Genç
// Description: Many customers want the same seats at the same moment.

package booking;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

final class RushDemo {

    private RushDemo() {
    }

    static void run(BookingService service, int showId, int seats, int customers) throws SQLException, BookingException {

        AtomicInteger successful = new AtomicInteger();
        AtomicInteger refused = new AtomicInteger();
        AtomicInteger errors = new AtomicInteger();
        long start = System.nanoTime();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 1000; i++) {
                int customer = 1 + i % customers;
                executor.execute(() -> {
                    try {
                        service.book(customer, showId, randomSeats(seats));
                        successful.incrementAndGet();
                    } catch (BookingException e) {
                        refused.incrementAndGet();
                    } catch (SQLException e) {
                        errors.incrementAndGet();
                    }
                });
            }
        }

        System.out.println("1000 customers tried to book 3 random seats at the same time:");
        System.out.println("  " + successful + " bookings, " + refused + " refused, " + errors + " errors, "
                + (System.nanoTime() - start) / 1_000_000 + " ms");

        long taken = service.seatPlan(showId).chars().filter(seat -> seat == 'X').count();
        System.out.println("  Taken seats: " + taken + " = " + successful + " bookings x 3 seats");
    }

    private static List<Integer> randomSeats(int seats) {
        Random random = new Random();
        List<Integer> result = new ArrayList<>();
        while (result.size() < 3) {
            int seat = 1 + random.nextInt(seats);
            if (!result.contains(seat)) {
                result.add(seat);
            }
        }
        return result;
    }
}
