// 144-Ref.java
// Author: Furkan Yavuz Genç
// Description: The position of a cell, for example B3.

package sheet;

public record Ref(int column, int row) implements Comparable<Ref> {

    public static final int COLUMNS = 26;
    public static final int ROWS = 200;

    public static boolean exists(int column, int row) {
        return column >= 0 && column < COLUMNS && row >= 0 && row < ROWS;
    }

    public static Ref of(String text) {
        return new Ref(text.charAt(0) - 'A', Integer.parseInt(text.substring(1)) - 1);
    }

    @Override
    public int compareTo(Ref other) {
        return row != other.row ? Integer.compare(row, other.row) : Integer.compare(column, other.column);
    }

    @Override
    public String toString() {
        return "" + (char) ('A' + column) + (row + 1);
    }
}
