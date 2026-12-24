// 134-SudokuSolver.java
// Author: Furkan Yavuz Genç
// Description: Translates a Sudoku to an exact cover problem.

package sudoku;

import cover.ExactCover;
import cover.ExactCover.Result;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/*
 * A row of the table means "put digit d in cell (r, c)". It fulfills four
 * conditions, and in a solved Sudoku every condition is fulfilled exactly once:
 *
 *   cell (r, c) has a digit
 *   row r contains d
 *   column c contains d
 *   box b contains d
 */
public final class SudokuSolver {

    // solutions contains at most the wanted number.
    // guesses = 0: every step has only one possibility
    public record Solution(List<Grid> solutions, long steps, long guesses, boolean complete) {

        public boolean isUnique() {
            return complete && solutions.size() == 1;
        }
    }

    private SudokuSolver() {
    }

    public static Solution solve(Grid grid, int maxSolutions) {
        return solve(grid, maxSolutions, Long.MAX_VALUE, null);
    }

    // Stops after a number of steps. "complete" is false in this case.
    public static Solution solve(Grid grid, int maxSolutions, long maxSteps) {
        return solve(grid, maxSolutions, maxSteps, null);
    }

    // With "random", the possibilities are tried in a random order.
    static Solution solve(Grid grid, int maxSolutions, long maxSteps, Random random) {

        int size = grid.size();
        int cells = grid.cellCount();
        List<Integer> rows = new ArrayList<>();

        for (int cell = 0; cell < cells; cell++) {
            for (int digit = 0; digit < size; digit++) {
                // A clue leaves only one possibility for its cell.
                if (grid.get(cell) == 0 || grid.get(cell) == digit + 1) {
                    rows.add(cell * size + digit);
                }
            }
        }

        if (random != null) {
            Collections.shuffle(rows, random);
        }

        ExactCover cover = new ExactCover(4 * cells, 0);

        for (int id : rows) {
            int cell = id / size;
            int digit = id % size;
            int row = cell / size;
            int col = cell % size;
            int box = row / grid.box() * grid.box() + col / grid.box();
            cover.addRow(id, cell, cells + row * size + digit, 2 * cells + col * size + digit,
                    3 * cells + box * size + digit);
        }

        List<Grid> solutions = new ArrayList<>();

        Result result = cover.solve(maxSteps, chosen -> {
            int[] values = new int[cells];
            for (int id : chosen) {
                values[id / size] = id % size + 1;
            }
            solutions.add(new Grid(grid.box(), values));
            return solutions.size() < maxSolutions;
        });

        return new Solution(solutions, result.steps(), result.choices(), result.complete());
    }
}
