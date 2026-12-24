// 053-PrimeNumberExplorerApp.java
// Author: Furkan Yavuz Genç
// Description: A console menu for listing primes, factorizing numbers,
// finding twin primes and exploring how the sieve works.

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

public class PrimeNumberExplorerApp {

    private static final int SIEVE_LIMIT = 10_000_000;
    private static final int MAX_LISTED = 500;

    private static final Scanner scanner = new Scanner(System.in);

    private static PrimeSieve sieve;
    private static PrimeFactorizer factorizer;

    public static void main(String[] args) {

        System.out.println("Preparing all primes up to " + SIEVE_LIMIT + "...");
        sieve = new PrimeSieve(SIEVE_LIMIT);
        factorizer = new PrimeFactorizer(sieve);

        boolean running = true;

        while (running) {

            showMenu();
            String choice = readLine("Enter your choice: ");

            // A null value means that the input has ended.
            if (choice == null) {
                break;
            }

            try {
                switch (choice) {
                    case "1" -> listPrimes();
                    case "2" -> analyzeNumber();
                    case "3" -> showTwinPrimes();
                    case "4" -> showDensity();
                    case "5" -> SieveDemo.printSteps((int) readNumber("Grid size (10-200): ", 10, 200));
                    case "6" -> SieveDemo.compareSpeed(new int[]{10_000, 100_000, 1_000_000, 5_000_000});
                    case "7" -> running = false;
                    default -> System.out.println("Invalid choice! Please select 1-7.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }

        System.out.println("\nGoodbye!");
    }

    private static void showMenu() {

        System.out.println("\n===== PRIME NUMBER EXPLORER =====");
        System.out.println("1. List Primes in a Range");
        System.out.println("2. Analyze a Number (prime check and factors)");
        System.out.println("3. Find Twin Primes");
        System.out.println("4. Show Prime Density");
        System.out.println("5. Watch the Sieve Step by Step");
        System.out.println("6. Compare Sieve and Trial Division");
        System.out.println("7. Exit");
    }

    private static void listPrimes() {

        int start = (int) readNumber("Start: ", 0, SIEVE_LIMIT);
        int end = (int) readNumber("End: ", start, SIEVE_LIMIT);

        printAll(sieve.primesBetween(start, end), "primes", 10, 9);
    }

    private static void showTwinPrimes() {

        int limit = (int) readNumber("Find twin primes up to: ", 5, SIEVE_LIMIT);
        printAll(sieve.twinPrimesUpTo(limit), "twin prime pairs", 5, 20);
    }

    // Print a list in columns, but keep very long lists readable.
    private static void printAll(List<?> items, String name, int columns, int width) {

        int shown = Math.min(items.size(), MAX_LISTED);

        System.out.println("\nFound " + items.size() + " " + name + ".");

        for (int i = 0; i < shown; i++) {

            System.out.printf("%" + width + "s", items.get(i));

            if ((i + 1) % columns == 0 || i == shown - 1) {
                System.out.println();
            }
        }

        if (shown < items.size()) {
            System.out.println("... only the first " + shown + " are shown.");
        }
    }

    private static void analyzeNumber() {

        long number = readNumber("Enter a number: ", 2, factorizer.maxNumber());
        Map<Long, Integer> factors = factorizer.factorize(number);

        // A prime number has exactly one prime factor: itself.
        if (factors.containsKey(number)) {
            System.out.println(number + " is PRIME.");
        } else {
            System.out.println(number + " is NOT prime.");
            System.out.println("Prime factors: " + PrimeFactorizer.format(factors));
        }

        System.out.println("Number of divisors: " + PrimeFactorizer.countDivisors(factors));
    }

    // Compare the real prime count with the estimate n / ln(n).
    private static void showDensity() {

        System.out.printf("%n%10s %10s %12s %10s%n", "Up to", "Primes", "n / ln(n)", "Density");

        for (int limit = 10; limit <= SIEVE_LIMIT; limit *= 10) {

            int count = sieve.countUpTo(limit);

            System.out.printf(Locale.ROOT, "%10d %10d %12.0f %9.2f%%%n",
                    limit, count, limit / Math.log(limit), 100.0 * count / limit);
        }

        System.out.println("Primes become rarer as the numbers grow.");
    }

    private static long readNumber(String prompt, long min, long max) {

        String line = readLine(prompt);

        if (line == null) {
            throw new IllegalArgumentException("Input ended unexpectedly.");
        }

        try {
            long number = Long.parseLong(line);

            if (number >= min && number <= max) {
                return number;
            }
        } catch (NumberFormatException e) {
            // Fall through to the shared message below.
        }

        throw new IllegalArgumentException(
                "Please enter a whole number between " + min + " and " + max + ".");
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.hasNextLine() ? scanner.nextLine().trim() : null;
    }
}
