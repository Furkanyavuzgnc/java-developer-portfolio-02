// 134-Grid.java
// Author: Furkan Yavuz Genç
// Description: A Sudoku with 4x4, 9x9 or 16x16 cells. It never changes.

package sudoku;

import java.util.Arrays;
import java.util.Locale;

public final class Grid {

    private static final String SYMBOLS = ".123456789ABCDEFG";

    private final int box;
    private final int size;

    // 0 = empty
    private final int[] cells;

    Grid(int box, int[] cells) {
        this.box = box;
        this.size = box * box;
        this.cells = cells.clone();
    }

    public static Grid empty(int box) {
        return new Grid(box, new int[box * box * box * box]);
    }

    // Empty cells are '.' or '0'. Spaces and lines are ignored.
    public static Grid parse(String text) {

        String symbols = text.replaceAll("[\\s|+-]", "").replace('0', '.').toUpperCase(Locale.ROOT);
        int box = switch (symbols.length()) {
            case 16 -> 2;
            case 81 -> 3;
            case 256 -> 4;
            default -> throw new IllegalArgumentException("A Sudoku has 16, 81 or 256 cells, not "
                    + symbols.length() + ".");
        };
        int[] cells = new int[symbols.length()];

        for (int i = 0; i < cells.length; i++) {
            cells[i] = SYMBOLS.indexOf(symbols.charAt(i));
            if (cells[i] < 0 || cells[i] > box * box) {
                throw new IllegalArgumentException("Invalid symbol: " + symbols.charAt(i));
            }
        }

        return new Grid(box, cells);
    }

    public int box() {
        return box;
    }

    public int size() {
        return size;
    }

    public int cellCount() {
        return cells.length;
    }

    public int get(int index) {
        return cells[index];
    }

    public Grid with(int index, int value) {
        Grid copy = new Grid(box, cells);
        copy.cells[index] = value;
        return copy;
    }

    public int clues() {
        return (int) Arrays.stream(cells).filter(value -> value != 0).count();
    }

    // The puzzle in one line, so it can be copied.
    public String toLine() {
        StringBuilder line = new StringBuilder();
        for (int value : cells) {
            line.append(SYMBOLS.charAt(value));
        }
        return line.toString();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Grid grid && Arrays.equals(cells, grid.cells);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(cells);
    }

    @Override
    public String toString() {

        String line = ("+" + "-".repeat(2 * box + 1)).repeat(box) + "+\n";
        StringBuilder text = new StringBuilder();

        for (int row = 0; row < size; row++) {
            text.append(row % box == 0 ? line : "");
            for (int col = 0; col < size; col++) {
                text.append(col % box == 0 ? "| " : "").append(SYMBOLS.charAt(cells[row * size + col])).append(' ');
            }
            text.append("|\n");
        }

        return text.append(line).toString();
    }
}
