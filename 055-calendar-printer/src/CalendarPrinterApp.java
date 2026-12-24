// 055-CalendarPrinterApp.java
// Author: Furkan Yavuz Genç
// Description: A console menu for printing calendars, managing holidays and
// calculating with dates.

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.MonthDay;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class CalendarPrinterApp {

    private static final Scanner scanner = new Scanner(System.in);
    private static final HolidayCalendar holidays = new HolidayCalendar();
    private static final DateCalculator calculator = new DateCalculator(holidays);

    private static DayOfWeek firstDay = DayOfWeek.MONDAY;

    public static void main(String[] args) {

        // Two example holidays. More can be added from the menu.
        holidays.addYearly(MonthDay.of(1, 1), "New Year's Day");
        holidays.addYearly(MonthDay.of(5, 1), "Labour Day");

        try {
            boolean running = true;

            while (running) {
                showMenu();
                running = runChoice(readLine("Enter your choice: "));
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }

        System.out.println("Goodbye!");
    }

    private static void showMenu() {

        System.out.println("\n===== CALENDAR PRINTER =====");
        System.out.println("1. Print a Month");
        System.out.println("2. Print a Year");
        System.out.println("3. Difference Between Two Dates");
        System.out.println("4. Count Workdays");
        System.out.println("5. Add Workdays to a Date");
        System.out.println("6. Add a Holiday");
        System.out.println("7. List Holidays");
        System.out.println("8. Change First Day of Week (" + name(firstDay) + ")");
        System.out.println("9. Exit");
    }

    // Run one option. Returns false when the user wants to exit.
    private static boolean runChoice(String choice) {

        try {
            switch (choice) {
                case "1" -> printMonth();
                case "2" -> printYear();
                case "3" -> showDifference();
                case "4" -> countWorkdays();
                case "5" -> addWorkdays();
                case "6" -> addHoliday();
                case "7" -> holidays.print();
                case "8" -> firstDay = firstDay == DayOfWeek.MONDAY
                        ? DayOfWeek.SUNDAY : DayOfWeek.MONDAY;
                case "9" -> {
                    return false;
                }
                default -> System.out.println("Invalid choice! Please select 1-9.");
            }
        } catch (DateTimeException e) {

            // This also covers impossible dates such as 2025-02-30.
            System.out.println("Error: That is not a valid date. Use the shown format.");
        } catch (NumberFormatException e) {
            System.out.println("Error: Please enter a whole number.");
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }

        return true;
    }

    private static void printMonth() {

        String text = readLine("Month (yyyy-MM, empty = this month): ");
        YearMonth month = text.isEmpty() ? YearMonth.now() : YearMonth.parse(text);

        System.out.println();
        new CalendarRenderer(firstDay, holidays).renderMonth(month).forEach(System.out::println);
        System.out.println("* = holiday");
    }

    private static void printYear() {

        int year = readNumber("Year (1-9999): ", 1, 9999);
        System.out.println("\n" + new CalendarRenderer(firstDay, holidays).renderYear(year));
        System.out.println(year + (YearMonth.of(year, 2).lengthOfMonth() == 29
                ? " is a leap year." : " is not a leap year."));
    }

    private static void showDifference() {

        LocalDate start = readDate("Start date (yyyy-MM-dd): ");
        LocalDate end = readDate("End date (yyyy-MM-dd): ");

        System.out.println("Difference: " + calculator.describeDifference(start, end));
        System.out.println("From " + name(start.getDayOfWeek()) + " to " + name(end.getDayOfWeek()));
    }

    private static void countWorkdays() {

        LocalDate start = readDate("Start date (yyyy-MM-dd): ");
        LocalDate end = readDate("End date (yyyy-MM-dd): ");

        System.out.println("Workdays: " + calculator.countWorkdays(start, end)
                + " (both dates included)");
    }

    private static void addWorkdays() {

        LocalDate start = readDate("Start date (yyyy-MM-dd): ");
        LocalDate result = calculator.addWorkdays(start, readNumber("Workdays (1-5000): ", 1, 5000));

        System.out.println("Result: " + result + ", " + name(result.getDayOfWeek()));
    }

    private static void addHoliday() {

        LocalDate date = readDate("Holiday date (yyyy-MM-dd): ");
        String name = readLine("Name: ");

        if (name.isEmpty()) {
            throw new IllegalArgumentException("The name cannot be empty.");
        }

        if (readLine("Repeat every year? (y/n): ").equalsIgnoreCase("y")) {
            holidays.addYearly(MonthDay.from(date), name);
        } else {
            holidays.addSingle(date, name);
        }

        System.out.println("The holiday was added.");
    }

    private static String name(DayOfWeek day) {
        return day.getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    private static LocalDate readDate(String prompt) {
        return LocalDate.parse(readLine(prompt));
    }

    private static int readNumber(String prompt, int min, int max) {

        int number = Integer.parseInt(readLine(prompt));

        if (number < min || number > max) {
            throw new IllegalArgumentException(
                    "Please enter a number between " + min + " and " + max + ".");
        }

        return number;
    }

    // Throws NoSuchElementException when the input has ended.
    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
