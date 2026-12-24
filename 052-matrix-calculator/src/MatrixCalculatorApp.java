// 052-MatrixCalculatorApp.java
// Author: Furkan Yavuz Genç
// Description: A console matrix calculator that works with two
// matrices, A and B, and can store the last result back into them.

import java.util.NoSuchElementException;

public class MatrixCalculatorApp {

    // The recursive determinant becomes slow for larger matrices.
    private static final int MAX_SIZE = 8;

    private static final ConsoleReader reader = new ConsoleReader();

    // The calculator starts with two example matrices.
    private static Matrix matrixA = new Matrix(new double[][]{{2, 1}, {5, 3}});
    private static Matrix matrixB = Matrix.identity(2);
    private static Matrix lastResult;

    public static void main(String[] args) {

        System.out.println("Welcome to the Matrix Calculator!");
        System.out.println("A and B start with example values.");

        try {
            boolean running = true;

            while (running) {
                showMenu();
                running = runChoice(reader.readInt("Enter your choice: ", 0, 11));
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }

        System.out.println("Goodbye!");
    }

    private static void showMenu() {

        System.out.println("\n===== MATRIX CALCULATOR =====");
        System.out.println("A: " + matrixA.size() + "   B: " + matrixB.size());
        System.out.println("-----------------------------");
        System.out.println(" 1. Enter Matrix A");
        System.out.println(" 2. Enter Matrix B");
        System.out.println(" 3. Show Matrices");
        System.out.println(" 4. A + B");
        System.out.println(" 5. A - B");
        System.out.println(" 6. A x B");
        System.out.println(" 7. Multiply A by a Number");
        System.out.println(" 8. Transpose of A");
        System.out.println(" 9. Determinant of A");
        System.out.println("10. Inverse of A");
        System.out.println("11. Store Last Result in A or B");
        System.out.println(" 0. Exit");
    }

    // Run one menu option. Returns false when the user wants to exit.
    private static boolean runChoice(int choice) {

        try {
            switch (choice) {
                case 0 -> {
                    return false;
                }
                case 1 -> matrixA = enterMatrix("A");
                case 2 -> matrixB = enterMatrix("B");
                case 3 -> showMatrices();
                case 4 -> showResult("A + B", matrixA.add(matrixB));
                case 5 -> showResult("A - B", matrixA.subtract(matrixB));
                case 6 -> showResult("A x B", matrixA.multiply(matrixB));
                case 7 -> multiplyByNumber();
                case 8 -> showResult("Transpose of A", matrixA.transpose());
                case 9 -> System.out.println("\nDeterminant of A = "
                        + Matrix.format(matrixA.determinant()));
                case 10 -> showInverse();
                case 11 -> storeLastResult();
                default -> System.out.println("Invalid choice!");
            }
        } catch (IllegalArgumentException e) {

            // For example: the sizes of A and B do not match.
            System.out.println("Error: " + e.getMessage());
        }

        return true;
    }

    private static Matrix enterMatrix(String name) {

        System.out.println("\nEnter the size of matrix " + name + ".");
        int rows = reader.readInt("Rows (1-" + MAX_SIZE + "): ", 1, MAX_SIZE);
        int columns = reader.readInt("Columns (1-" + MAX_SIZE + "): ", 1, MAX_SIZE);

        System.out.println("Enter each row with spaces between numbers, for example: 1 2.5 1/3");
        Matrix matrix = reader.readMatrix(rows, columns);

        System.out.println("\nMatrix " + name + ":\n" + matrix);
        return matrix;
    }

    private static void showMatrices() {

        System.out.println("\nMatrix A:\n" + matrixA);
        System.out.println("Matrix B:\n" + matrixB);

        if (lastResult != null) {
            System.out.println("Last result:\n" + lastResult);
        }
    }

    private static void multiplyByNumber() {

        double factor = reader.readNumber("Enter a number: ");
        showResult("A x " + Matrix.format(factor), matrixA.multiply(factor));
    }

    // Show the inverse and prove it: A x inverse(A) must be the identity.
    private static void showInverse() {

        Matrix inverse = matrixA.inverse();

        showResult("Inverse of A", inverse);
        System.out.println("Check, A x inverse:\n" + matrixA.multiply(inverse));
    }

    private static void showResult(String title, Matrix result) {

        lastResult = result;
        System.out.println("\n" + title + ":\n" + result);
    }

    private static void storeLastResult() {

        if (lastResult == null) {
            System.out.println("There is no result to store yet.");
            return;
        }

        String target = reader.readLine("Store in A or B? ");

        if (target.equalsIgnoreCase("A")) {
            matrixA = lastResult;
        } else if (target.equalsIgnoreCase("B")) {
            matrixB = lastResult;
        } else {
            System.out.println("Please enter A or B.");
            return;
        }

        System.out.println("The last result was stored.");
    }
}
