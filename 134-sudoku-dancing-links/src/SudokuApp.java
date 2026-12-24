// 134-SudokuApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu.

import cover.ExactCover.Result;
import queens.QueensPuzzle;
import sudoku.Grid;
import sudoku.SudokuGenerator;
import sudoku.SudokuGenerator.Difficulty;
import sudoku.SudokuSolver;
import sudoku.SudokuSolver.Solution;

import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

public class SudokuApp {

    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {

        System.out.println("===== SUDOKU WITH DANCING LINKS =====");

        try {
            while (true) {

                System.out.println("\n1. Solve a Sudoku");
                System.out.println("2. Generate a Sudoku");
                System.out.println("3. Speed Test");
                System.out.println("4. N Queens Problem");
                System.out.println("5. Exit");

                switch (readLine("Enter your choice: ")) {
                    case "1" -> solve();
                    case "2" -> generate();
                    case "3" -> speedTest();
                    case "4" -> queens();
                    case "5" -> {
                        System.out.println("Goodbye!");
                        return;
                    }
                    default -> System.out.println("Invalid choice! Please select 1-5.");
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }
    }

    private static void solve() {

        System.out.println("Enter all cells in one line, '.' for an empty cell (nothing = example):");
        String line = readLine("> ");

        try {
            Grid grid = Grid.parse(line.isEmpty()
                    ? "53..7....6..195....98....6.8...6...34..8.3..17...2...6.6....28....419..5....8..79" : line);
            System.out.print(grid);

            Solution result = SudokuSolver.solve(grid, 2, 5_000_000);

            if (result.solutions().isEmpty()) {
                System.out.println(result.complete() ? "This Sudoku has no solution." : "The search takes too long.");
                return;
            }

            System.out.print(result.solutions().getFirst());
            System.out.println(result.solutions().size() > 1 ? "This is one of several solutions."
                    : result.complete() ? "This is the only solution. " + result.steps() + " steps, "
                    + result.guesses() + " of them with several possibilities." : "The search was stopped.");
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void generate() {

        String size = readLine("Size (4, 9 or 16): ");
        int box = switch (size) {
            case "4" -> 2;
            case "9" -> 3;
            case "16" -> 4;
            default -> 0;
        };

        if (box == 0) {
            System.out.println("Error: This size is not possible.");
            return;
        }

        try {
            Difficulty difficulty = Difficulty.valueOf(readLine("Difficulty (easy, medium, hard): ")
                    .toUpperCase(Locale.ROOT));
            Grid puzzle = new SudokuGenerator(new Random()).generate(box, difficulty);
            System.out.print(puzzle);
            System.out.println(puzzle.clues() + " clues. In one line:");
            System.out.println(puzzle.toLine());
        } catch (IllegalArgumentException e) {
            System.out.println("Error: Please enter easy, medium or hard.");
        }
    }

    private static void speedTest() {

        System.out.println("Generating 200 hard puzzles...");
        SudokuGenerator generator = new SudokuGenerator(new Random(134));
        List<Grid> puzzles = Stream.generate(() -> generator.generate(3, Difficulty.HARD))
                .limit(200).toList();

        // The second round is faster, because the JVM has compiled the code.
        for (int round = 1; round <= 2; round++) {
            long start = System.nanoTime();
            long steps = 0;
            for (Grid puzzle : puzzles) {
                steps += SudokuSolver.solve(puzzle, 2).steps();
            }
            System.out.printf(Locale.ROOT, "Round %d: %.2f ms per puzzle, %d steps on average%n", round,
                    (System.nanoTime() - start) / 1e6 / puzzles.size(), steps / puzzles.size());
        }
    }

    private static void queens() {

        try {
            int size = Integer.parseInt(readLine("Size of the board (1-12): "));

            if (size < 1 || size > 12) {
                throw new NumberFormatException();
            }

            AtomicReference<List<Integer>> first = new AtomicReference<>();
            Result result = QueensPuzzle.solve(size, queens -> {
                first.compareAndSet(null, queens);
                return true;
            });

            if (first.get() != null) {
                System.out.print(QueensPuzzle.draw(size, first.get()));
            }
            System.out.println(result.solutions() + " solutions");
        } catch (NumberFormatException e) {
            System.out.println("Error: Please enter a number from 1 to 12.");
        }
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
