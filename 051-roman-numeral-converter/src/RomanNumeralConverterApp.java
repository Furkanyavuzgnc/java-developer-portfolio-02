// 051-RomanNumeralConverterApp.java
// Author: Furkan Yavuz Genç
// Description: A console menu for converting Roman numerals, showing
// the conversion steps, printing tables and adding Roman numerals.

import java.util.List;
import java.util.Scanner;

public class RomanNumeralConverterApp {

    private static final int TABLE_COLUMNS = 4;
    private static final int MAX_TABLE_SIZE = 200;

    private static final Scanner scanner = new Scanner(System.in);
    private static final RomanNumeralConverter converter = new RomanNumeralConverter();

    public static void main(String[] args) {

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
                    case "1" -> convertNumber();
                    case "2" -> convertRoman();
                    case "3" -> printTable();
                    case "4" -> addRomanNumerals();
                    case "5" -> running = false;
                    default -> System.out.println("Invalid choice! Please select 1-5.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Error: Please enter a whole number.");
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }

        System.out.println("\nVale! (Goodbye!)");
    }

    private static void showMenu() {

        System.out.println("\n===== ROMAN NUMERAL CONVERTER =====");
        System.out.println("1. Number to Roman Numeral");
        System.out.println("2. Roman Numeral to Number");
        System.out.println("3. Print Conversion Table");
        System.out.println("4. Add Two Roman Numerals");
        System.out.println("5. Exit");
    }

    // Convert a number and show how the result was built.
    private static void convertNumber() {

        int number = readInt("Enter a number (1-3999): ");

        // Convert first, so that an invalid number prints only the error.
        List<ConversionStep> steps = converter.explain(number);

        System.out.println("\nSteps:");

        for (ConversionStep step : steps) {
            System.out.printf("  take %-2s (%4d), remaining: %d%n",
                    step.symbol(), step.value(), step.remaining());
        }

        System.out.println("Result: " + number + " = " + converter.toRoman(number));
    }

    private static void convertRoman() {

        String roman = readRequired("Enter a Roman numeral: ");
        int number = converter.toNumber(roman);

        System.out.println("Result: " + converter.toRoman(number) + " = " + number);
    }

    // Print all numerals in a range as aligned columns.
    private static void printTable() {

        int start = readInt("Start: ");
        int end = readInt("End: ");

        if (start > end) {
            throw new IllegalArgumentException("Start cannot be greater than end.");
        }

        // Use long so that extreme values cannot overflow the size check.
        if ((long) end - start + 1 > MAX_TABLE_SIZE) {
            throw new IllegalArgumentException(
                    "The table can show at most " + MAX_TABLE_SIZE + " numbers.");
        }

        for (int number = start; number <= end; number++) {

            System.out.printf("%5d %-16s", number, converter.toRoman(number));

            if ((number - start + 1) % TABLE_COLUMNS == 0 || number == end) {
                System.out.println();
            }
        }
    }

    private static void addRomanNumerals() {

        int first = converter.toNumber(readRequired("First Roman numeral: "));
        int second = converter.toNumber(readRequired("Second Roman numeral: "));
        int sum = first + second;

        System.out.println("Result: " + converter.toRoman(first) + " + "
                + converter.toRoman(second) + " = " + converter.toRoman(sum)
                + " (" + first + " + " + second + " = " + sum + ")");
    }

    private static int readInt(String prompt) {
        return Integer.parseInt(readRequired(prompt));
    }

    // Read a line that must exist, otherwise report an input error.
    private static String readRequired(String prompt) {

        String line = readLine(prompt);

        if (line == null) {
            throw new IllegalArgumentException("Input ended unexpectedly.");
        }

        return line;
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.hasNextLine() ? scanner.nextLine().trim() : null;
    }
}
