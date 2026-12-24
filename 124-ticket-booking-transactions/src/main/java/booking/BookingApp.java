// 124-BookingApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu.

package booking;

import booking.BookingService.Booking;
import booking.db.Database;
import booking.db.Transactions;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class BookingApp {

    private static final int SHOWS = 3;
    private static final int SEATS = 60;
    private static final int CUSTOMERS = 50;

    private static final Scanner scanner = new Scanner(System.in);

    private static int customer = 1;

    public static void main(String[] args) throws SQLException {

        BookingService service = new BookingService(new Transactions(
                Database.create("tickets", SHOWS, SEATS, CUSTOMERS, 20_000)));

        System.out.println("===== TICKET BOOKING =====");

        try {
            while (true) {

                System.out.println("\n1. Show the Seats");
                System.out.println("2. Book Seats");
                System.out.println("3. My Bookings and Balance");
                System.out.println("4. Cancel a Booking");
                System.out.println("5. Change the Customer (now " + customer + ")");
                System.out.println("6. Simulate a Rush on Show 3");
                System.out.println("7. Exit");

                try {
                    switch (readLine("Enter your choice: ")) {
                        case "1" -> showSeats(service, readNumber("Show", SHOWS));
                        case "2" -> book(service);
                        case "3" -> showBookings(service);
                        case "4" -> {
                            int refund = service.cancel(customer, readNumber("Booking number", 1_000_000));
                            System.out.println("Cancelled. " + euros(refund) + " were paid back.");
                        }
                        case "5" -> customer = readNumber("Customer", CUSTOMERS);
                        case "6" -> RushDemo.run(service, 3, SEATS, CUSTOMERS);
                        case "7" -> {
                            System.out.println("Goodbye!");
                            return;
                        }
                        default -> System.out.println("Invalid choice! Please select 1-7.");
                    }
                } catch (BookingException e) {
                    System.out.println("Not possible: " + e.getMessage());
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }
    }

    private static void showSeats(BookingService service, int show) throws SQLException, BookingException {

        String plan = service.seatPlan(show);

        for (int row = 0; row < plan.length(); row += 10) {
            System.out.printf("%2d-%2d  %s%n", row + 1, row + 10,
                    plan.substring(row, row + 10).replace("", " ").strip());
        }

        System.out.println("Seats 1-10 cost 25 EUR, all others 15 EUR. X = taken");
    }

    private static void book(BookingService service) throws SQLException, BookingException {

        int show = readNumber("Show", SHOWS);
        List<Integer> seats = new ArrayList<>();

        for (String part : readLine("Seats (for example 11 12 13): ").split("[ ,]+")) {
            if (!part.matches("\\d{1,4}")) {
                System.out.println("Please enter numbers only.");
                return;
            }
            seats.add(Integer.parseInt(part));
        }

        Booking booking = service.book(customer, show, seats);
        System.out.println("Booking " + booking.id() + ": seats " + booking.seats() + " for "
                + euros(booking.totalCents()));
    }

    private static void showBookings(BookingService service) throws SQLException, BookingException {
        System.out.println("Balance: " + euros(service.balance(customer)));
        for (Booking booking : service.bookings(customer)) {
            System.out.println("Booking " + booking.id() + ": show " + booking.showId() + ", seats "
                    + booking.seats() + ", " + euros(booking.totalCents()));
        }
    }

    private static String euros(int cents) {
        return String.format(Locale.ROOT, "%.2f EUR", cents / 100.0);
    }

    private static int readNumber(String prompt, int max) {

        while (true) {
            String input = readLine(prompt + " (1-" + max + "): ");
            if (input.matches("\\d{1,7}") && Integer.parseInt(input) >= 1 && Integer.parseInt(input) <= max) {
                return Integer.parseInt(input);
            }
            System.out.println("Please enter a number from 1 to " + max + ".");
        }
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
