// 134-QueensPuzzle.java
// Author: Furkan Yavuz Genç
// Description: Another problem for the same algorithm: n queens that do not
// attack each other.

package queens;

import cover.ExactCover;
import cover.ExactCover.Result;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

public final class QueensPuzzle {

    private QueensPuzzle() {
    }

    // Every row and every column has exactly one queen: required. A diagonal
    // has at most one: optional.
    public static Result solve(int size, Predicate<List<Integer>> listener) {

        ExactCover cover = new ExactCover(2 * size, 4 * size - 2);

        for (int row = 0; row < size; row++) {
            for (int col = 0; col < size; col++) {
                cover.addRow(row * size + col, row, size + col, 2 * size + row + col,
                        4 * size - 1 + row - col + size - 1);
            }
        }

        return cover.solve(Long.MAX_VALUE, listener);
    }

    public static String draw(int size, List<Integer> queens) {
        StringBuilder text = new StringBuilder();
        for (int row = 0; row < size; row++) {
            String[] line = new String[size];
            Arrays.fill(line, ".");
            for (int queen : queens) {
                if (queen / size == row) {
                    line[queen % size] = "Q";
                }
            }
            text.append(String.join(" ", line)).append('\n');
        }
        return text.toString();
    }
}
