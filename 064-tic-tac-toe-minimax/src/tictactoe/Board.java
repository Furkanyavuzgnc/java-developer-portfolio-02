// 064-Board.java
// Author: Furkan Yavuz Genç
// Description: The game board. It knows the rules: legal moves, winning
// lines and draws.

package tictactoe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Board {

    public static final int CELLS = 9;
    public static final char EMPTY = ' ';

    // All rows, columns and diagonals.
    private static final int[][] LINES = {
            {0, 1, 2}, {3, 4, 5}, {6, 7, 8},
            {0, 3, 6}, {1, 4, 7}, {2, 5, 8},
            {0, 4, 8}, {2, 4, 6}};

    private final char[] cells = new char[CELLS];

    public Board() {
        Arrays.fill(cells, EMPTY);
    }

    public boolean isFree(int cell) {
        return cell >= 0 && cell < CELLS && cells[cell] == EMPTY;
    }

    public void place(int cell, char player) {

        if (!isFree(cell)) {
            throw new IllegalArgumentException("This cell is not free.");
        }

        cells[cell] = player;
    }

    // Minimax tries a move and takes it back, instead of copying the board.
    public void clear(int cell) {
        cells[cell] = EMPTY;
    }

    public List<Integer> freeCells() {

        List<Integer> free = new ArrayList<>();

        for (int cell = 0; cell < CELLS; cell++) {
            if (cells[cell] == EMPTY) {
                free.add(cell);
            }
        }

        return free;
    }

    public boolean hasWon(char player) {

        for (int[] line : LINES) {
            if (cells[line[0]] == player && cells[line[1]] == player && cells[line[2]] == player) {
                return true;
            }
        }

        return false;
    }

    public boolean isFull() {
        return freeCells().isEmpty();
    }

    // Free cells show their number, so that the player knows what to type.
    @Override
    public String toString() {

        StringBuilder text = new StringBuilder();

        for (int cell = 0; cell < CELLS; cell++) {

            text.append(' ').append(cells[cell] == EMPTY ? (char) ('1' + cell) : cells[cell]).append(' ');

            if (cell % 3 < 2) {
                text.append('|');
            } else if (cell < CELLS - 1) {
                text.append(System.lineSeparator()).append("---+---+---").append(System.lineSeparator());
            }
        }

        return text.toString();
    }
}
