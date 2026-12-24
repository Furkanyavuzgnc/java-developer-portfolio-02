// 054-NumberBaseInspectorApp.java
// Author: Furkan Yavuz Genç
// Description: A console menu for converting number bases and looking at the
// bits behind whole and decimal numbers.

import java.math.BigInteger;
import java.util.Scanner;

public class NumberBaseInspectorApp {

    private static final Scanner scanner = new Scanner(System.in);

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
                    case "1" -> convert();
                    case "2" -> IntegerInspector.printTwosComplement(
                            readLong("Enter a whole number: "));
                    case "3" -> showOperations();
                    case "4" -> showDecimal();
                    case "5" -> running = false;
                    default -> System.out.println("Invalid choice! Please select 1-5.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Error: That is not a valid number for this option.");
            } catch (ArithmeticException e) {

                // Math.toIntExact reports numbers that are too large for an int.
                System.out.println("Error: The number must fit into 32 bits.");
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }

        System.out.println("\nGoodbye!");
    }

    private static void showMenu() {

        System.out.println("\n===== NUMBER BASE INSPECTOR =====");
        System.out.println("1. Convert Between Bases");
        System.out.println("2. Show Two's Complement Bits");
        System.out.println("3. Try Bitwise Operations");
        System.out.println("4. Inspect a Decimal Number (IEEE 754)");
        System.out.println("5. Exit");
    }

    private static void convert() {

        int from = Integer.parseInt(readRequired("From base (2-36): "));
        BigInteger number = BaseConverter.parse(readRequired("Number: "), from);
        int to = Integer.parseInt(readRequired("To base (2-36): "));

        System.out.println("\nDivision steps:");

        for (BaseConverter.DivisionStep step : BaseConverter.explain(number, to)) {
            System.out.println("  " + step.value() + " / " + to + " = " + step.quotient()
                    + ", remainder digit " + step.digit());
        }

        System.out.println("Read the digits from bottom to top.");
        System.out.println("Result : " + BaseConverter.format(number, to));
        System.out.println("Decimal: " + number);
    }

    private static void showOperations() {

        int a = Math.toIntExact(readLong("First number (a): "));
        int b = Math.toIntExact(readLong("Second number (b): "));
        IntegerInspector.printOperations(a, b);
    }

    private static void showDecimal() {
        FloatInspector.print(Double.parseDouble(readRequired("Enter a decimal number: ")));
    }

    private static long readLong(String prompt) {
        return Long.parseLong(readRequired(prompt));
    }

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
