// 052-ConsoleReader.java
// Author: Furkan Yavuz Genç
// Description: Reads validated numbers and matrix rows from the console.
// Invalid input is explained and asked again.

import java.util.NoSuchElementException;
import java.util.Scanner;

public class ConsoleReader {

    private final Scanner scanner = new Scanner(System.in);

    // Throws NoSuchElementException when the input has ended.
    public String readLine(String prompt) {

        System.out.print(prompt);

        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("Input ended.");
        }

        return scanner.nextLine().trim();
    }

    public int readInt(String prompt, int min, int max) {

        while (true) {

            try {
                int number = Integer.parseInt(readLine(prompt));

                if (number >= min && number <= max) {
                    return number;
                }
            } catch (NumberFormatException e) {
                // Fall through to the shared message below.
            }

            System.out.println("Please enter a whole number between " + min + " and " + max + ".");
        }
    }

    public double readNumber(String prompt) {

        while (true) {

            try {
                return parseNumber(readLine(prompt));
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    // Read a matrix row by row, for example "1 2.5 -3".
    public Matrix readMatrix(int rows, int columns) {

        double[][] values = new double[rows][];

        for (int row = 0; row < rows; row++) {
            values[row] = readRow("Row " + (row + 1) + ": ", columns);
        }

        return new Matrix(values);
    }

    private double[] readRow(String prompt, int columns) {

        while (true) {

            String[] parts = readLine(prompt).split("\\s+");

            if (parts.length != columns) {
                System.out.println("Please enter exactly " + columns
                        + " numbers separated by spaces.");
                continue;
            }

            try {
                double[] row = new double[columns];

                for (int i = 0; i < columns; i++) {
                    row[i] = parseNumber(parts[i]);
                }

                return row;
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    // Accept decimal numbers and simple fractions such as 1/3.
    private double parseNumber(String text) {

        try {
            String[] parts = text.split("/", 2);
            double number = Double.parseDouble(parts[0]);

            if (parts.length == 2) {
                number /= Double.parseDouble(parts[1]);
            }

            // This rejects NaN, Infinity and division by zero.
            if (Double.isFinite(number)) {
                return number;
            }
        } catch (NumberFormatException e) {
            // Fall through to the shared message below.
        }

        throw new IllegalArgumentException("'" + text + "' is not a valid number.");
    }
}
