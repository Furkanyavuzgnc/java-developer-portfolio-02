// 134-SudokuGenerator.java
// Author: Furkan Yavuz Genç
// Description: Creates puzzles that have exactly one solution.

package sudoku;

import sudoku.SudokuSolver.Solution;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public final class SudokuGenerator {

    public enum Difficulty {
        // Many clues, and always a cell or a digit with only one possibility.
        EASY,
        // The same, but with as few clues as possible.
        MEDIUM,
        // Logic with single possibilities is not enough any more.
        HARD
    }

    // Large puzzles can have an extremely long search. Then we just try
    // something else.
    private static final long MAX_STEPS = 20_000;

    private final Random random;

    public SudokuGenerator(Random random) {
        this.random = random;
    }

    public Grid generate(int box, Difficulty difficulty) {

        while (true) {
            Grid puzzle = removeClues(randomSolution(box), difficulty);
            // Small puzzles have no hard variants, so accept every result.
            if (difficulty != Difficulty.HARD || box < 3
                    || SudokuSolver.solve(puzzle, 2).guesses() > 0) {
                return puzzle;
            }
        }
    }

    private Grid randomSolution(int box) {
        while (true) {
            Solution solution = SudokuSolver.solve(Grid.empty(box), 1, MAX_STEPS, random);
            if (!solution.solutions().isEmpty()) {
                return solution.solutions().getFirst();
            }
        }
    }

    // Try to remove every clue once. It stays if the puzzle would get a second
    // solution or would become too difficult.
    private Grid removeClues(Grid solved, Difficulty difficulty) {

        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < solved.cellCount(); i++) {
            order.add(i);
        }
        Collections.shuffle(order, random);

        int minClues = difficulty == Difficulty.EASY ? solved.cellCount() / 2 : 0;
        Grid puzzle = solved;

        for (int index : order) {

            if (puzzle.clues() <= minClues) {
                break;
            }

            Grid candidate = puzzle.with(index, 0);
            Solution solution = SudokuSolver.solve(candidate, 2, MAX_STEPS, null);

            if (solution.isUnique() && (difficulty == Difficulty.HARD || solution.guesses() == 0)) {
                puzzle = candidate;
            }
        }

        return puzzle;
    }
}
