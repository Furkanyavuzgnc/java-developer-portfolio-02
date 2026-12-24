// 064-TicTacToeApp.java
// Author: Furkan Yavuz Genç
// Description: A console tic-tac-toe game against the computer with hints
// and a score over several rounds.

import tictactoe.Board;
import tictactoe.MinimaxPlayer;

import java.util.Comparator;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class TicTacToeApp {

    private static final char HUMAN = 'X';
    private static final char COMPUTER = 'O';

    private static final Scanner scanner = new Scanner(System.in);
    private static final MinimaxPlayer computerPlayer = new MinimaxPlayer(COMPUTER, HUMAN);

    // This player rates the board from the view of the human.
    private static final MinimaxPlayer adviser = new MinimaxPlayer(HUMAN, COMPUTER);

    private static int humanWins;
    private static int computerWins;
    private static int draws;

    public static void main(String[] args) {

        System.out.println("===== TIC-TAC-TOE (MINIMAX) =====");
        System.out.println("You are X. Type a cell number, or 'hint' for help.");

        try {
            boolean humanStarts = true;

            do {
                playRound(humanStarts);
                humanStarts = !humanStarts;

                System.out.println("Score: you " + humanWins + ", computer " + computerWins
                        + ", draws " + draws);
            } while (readLine("\nPlay again? (y/n): ").equalsIgnoreCase("y"));
        } catch (NoSuchElementException e) {
            System.out.println();
        }

        System.out.println("Goodbye!");
    }

    private static void playRound(boolean humanTurn) {

        Board board = new Board();
        System.out.println("\nNew round. " + (humanTurn ? "You start." : "The computer starts."));

        while (true) {

            if (humanTurn) {
                System.out.println("\n" + board);
                board.place(readMove(board), HUMAN);
            } else {
                int cell = computerPlayer.chooseMove(board);
                board.place(cell, COMPUTER);
                System.out.println("\nThe computer plays " + (cell + 1) + " after examining "
                        + computerPlayer.examinedPositions() + " positions.");
            }

            if (board.hasWon(HUMAN)) {
                humanWins++;
                finish(board, "You win!");
                return;
            }

            if (board.hasWon(COMPUTER)) {
                computerWins++;
                finish(board, "The computer wins!");
                return;
            }

            if (board.isFull()) {
                draws++;
                finish(board, "It is a draw.");
                return;
            }

            humanTurn = !humanTurn;
        }
    }

    private static void finish(Board board, String message) {
        System.out.println("\n" + board + "\n\n" + message);
    }

    private static int readMove(Board board) {

        while (true) {

            String input = readLine("\nYour move: ");

            if (input.equalsIgnoreCase("hint")) {
                showHint(board);
                continue;
            }

            try {
                int cell = Integer.parseInt(input) - 1;

                if (board.isFree(cell)) {
                    return cell;
                }
            } catch (NumberFormatException e) {
                // Fall through to the shared message below.
            }

            System.out.println("Please enter the number of a free cell.");
        }
    }

    // Show what happens after each move if both sides play perfectly.
    private static void showHint(Board board) {

        adviser.rateMoves(board).stream()
                .sorted(Comparator.comparingInt(MinimaxPlayer.RatedMove::score).reversed())
                .forEach(move -> System.out.println("  " + (move.cell() + 1) + ": "
                        + (move.score() > 0 ? "win" : move.score() == 0 ? "draw" : "loss")));
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
