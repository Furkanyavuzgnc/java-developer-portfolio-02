// 052-Matrix.java
// Author: Furkan Yavuz Genç
// Description: An immutable matrix of decimal numbers that supports
// addition, subtraction, multiplication, transpose, determinant and inverse.

import java.util.Locale;

public final class Matrix {

    // Values smaller than this are treated as zero, because decimal
    // calculations leave tiny rounding errors such as 1.0E-17.
    private static final double EPSILON = 1e-10;

    private final double[][] values;
    private final int rows;
    private final int columns;

    public Matrix(double[][] source) {

        if (source.length == 0 || source[0].length == 0) {
            throw new IllegalArgumentException("A matrix needs at least one row and one column.");
        }

        rows = source.length;
        columns = source[0].length;
        values = new double[rows][];

        // Copy every row so that the caller cannot change this matrix later.
        for (int row = 0; row < rows; row++) {

            if (source[row].length != columns) {
                throw new IllegalArgumentException("All rows must have the same number of columns.");
            }

            values[row] = source[row].clone();
        }
    }

    // Create a square matrix with ones on the main diagonal.
    public static Matrix identity(int size) {

        double[][] result = new double[size][size];

        for (int i = 0; i < size; i++) {
            result[i][i] = 1;
        }

        return new Matrix(result);
    }

    public int rows() {
        return rows;
    }

    public int columns() {
        return columns;
    }

    public double get(int row, int column) {
        return values[row][column];
    }

    public boolean isSquare() {
        return rows == columns;
    }

    public String size() {
        return rows + "x" + columns;
    }

    public Matrix add(Matrix other) {

        requireSameSize(other, "add");
        double[][] result = new double[rows][columns];

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                result[row][column] = values[row][column] + other.values[row][column];
            }
        }

        return new Matrix(result);
    }

    // A - B is the same as A + (-1 * B).
    public Matrix subtract(Matrix other) {

        requireSameSize(other, "subtract");
        return add(other.multiply(-1));
    }

    // Multiply every value by a single number.
    public Matrix multiply(double factor) {

        double[][] result = new double[rows][columns];

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                result[row][column] = values[row][column] * factor;
            }
        }

        return new Matrix(result);
    }

    // Each result cell is the dot product of a row of A and a column of B.
    public Matrix multiply(Matrix other) {

        if (columns != other.rows) {
            throw new IllegalArgumentException(
                    "Cannot multiply " + size() + " by " + other.size()
                            + ": columns of the first must equal rows of the second.");
        }

        double[][] result = new double[rows][other.columns];

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < other.columns; column++) {
                for (int i = 0; i < columns; i++) {
                    result[row][column] += values[row][i] * other.values[i][column];
                }
            }
        }

        return new Matrix(result);
    }

    // Turn rows into columns.
    public Matrix transpose() {

        double[][] result = new double[columns][rows];

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                result[column][row] = values[row][column];
            }
        }

        return new Matrix(result);
    }

    // Recursive cofactor expansion along the first row.
    // The work grows like n!, which is fine for small matrices.
    public double determinant() {

        if (!isSquare()) {
            throw new IllegalArgumentException(
                    "Only square matrices have a determinant, but this one is " + size() + ".");
        }

        // Base case of the recursion.
        if (rows == 1) {
            return values[0][0];
        }

        double determinant = 0;

        for (int column = 0; column < columns; column++) {

            // Skip zeros, because their minor would not change the result.
            if (values[0][column] != 0) {
                determinant += values[0][column] * cofactor(0, column);
            }
        }

        return determinant;
    }

    // Inverse = transpose of the cofactor matrix divided by the determinant.
    public Matrix inverse() {

        double determinant = determinant();

        if (isPracticallyZero(determinant)) {
            throw new IllegalArgumentException("The determinant is 0, so there is no inverse.");
        }

        // The only cofactor of a 1x1 matrix is 1.
        if (rows == 1) {
            return new Matrix(new double[][]{{1 / determinant}});
        }

        double[][] cofactors = new double[rows][columns];

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                cofactors[row][column] = cofactor(row, column);
            }
        }

        return new Matrix(cofactors).transpose().multiply(1 / determinant);
    }

    // Compare the determinant with the size of the values in each row.
    // A fixed limit would wrongly reject matrices with very small values.
    private boolean isPracticallyZero(double determinant) {

        double scale = 1;

        for (double[] row : values) {

            double largest = 0;

            for (double value : row) {
                largest = Math.max(largest, Math.abs(value));
            }

            scale *= largest;
        }

        return Math.abs(determinant) <= EPSILON * scale;
    }

    // The determinant of the minor with a checkerboard sign (+ - + -).
    private double cofactor(int row, int column) {

        int sign = (row + column) % 2 == 0 ? 1 : -1;
        return sign * minor(row, column).determinant();
    }

    // Copy the matrix without the given row and column.
    private Matrix minor(int skippedRow, int skippedColumn) {

        double[][] result = new double[rows - 1][columns - 1];

        for (int row = 0; row < rows - 1; row++) {
            for (int column = 0; column < columns - 1; column++) {

                int sourceRow = row < skippedRow ? row : row + 1;
                int sourceColumn = column < skippedColumn ? column : column + 1;

                result[row][column] = values[sourceRow][sourceColumn];
            }
        }

        return new Matrix(result);
    }

    private void requireSameSize(Matrix other, String operation) {

        if (rows != other.rows || columns != other.columns) {
            throw new IllegalArgumentException(
                    "Cannot " + operation + " " + size() + " and " + other.size()
                            + ": both matrices must have the same size.");
        }
    }

    // Format one number: hide rounding errors and unnecessary decimals.
    public static String format(double value) {

        if (Math.abs(value) < EPSILON) {
            return "0";
        }

        // Too large or too small for four decimals: use scientific notation.
        if (Math.abs(value) >= 1e9 || Math.abs(value) < 1e-4) {
            return String.format(Locale.ROOT, "%.4e", value);
        }

        String text = String.format(Locale.ROOT, "%.4f", value);
        return text.replaceAll("\\.?0+$", "");
    }

    // Print the matrix with right-aligned columns.
    @Override
    public String toString() {

        int width = 0;

        for (double[] row : values) {
            for (double value : row) {
                width = Math.max(width, format(value).length());
            }
        }

        StringBuilder text = new StringBuilder();

        for (double[] row : values) {

            text.append("  |");

            for (double value : row) {
                text.append(' ').append(" ".repeat(width - format(value).length()))
                        .append(format(value));
            }

            text.append(" |").append(System.lineSeparator());
        }

        return text.toString();
    }
}
