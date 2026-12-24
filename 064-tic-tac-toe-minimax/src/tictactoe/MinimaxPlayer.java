// 064-MinimaxPlayer.java
// Author: Furkan Yavuz Genç
// Description: The computer player. It looks at all possible continuations
// of the game and assumes that both sides play perfectly.

package tictactoe;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MinimaxPlayer {

    private static final int WIN = 10;

    // A move with its result: positive is good for the computer.
    public record RatedMove(int cell, int score) {
    }

    private final char computer;
    private final char human;
    private final Random random = new Random();

    private int examinedPositions;

    public MinimaxPlayer(char computer, char human) {
        this.computer = computer;
        this.human = human;
    }

    // Choose one of the best moves. The random choice makes games different.
    public int chooseMove(Board board) {

        List<RatedMove> moves = rateMoves(board);
        int best = moves.stream().mapToInt(RatedMove::score).max().orElseThrow();
        List<RatedMove> bestMoves = moves.stream().filter(move -> move.score() == best).toList();

        return bestMoves.get(random.nextInt(bestMoves.size())).cell();
    }

    public List<RatedMove> rateMoves(Board board) {

        examinedPositions = 0;
        List<RatedMove> moves = new ArrayList<>();

        for (int cell : board.freeCells()) {
            board.place(cell, computer);
            moves.add(new RatedMove(cell, minimax(board, 1, false)));
            board.clear(cell);
        }

        return moves;
    }

    public int examinedPositions() {
        return examinedPositions;
    }

    // The recursion ends when the game is over. On the computer's turn the
    // best score counts, on the human's turn the worst one.
    private int minimax(Board board, int depth, boolean computerTurn) {

        examinedPositions++;

        // The depth makes quick wins better and late losses less bad.
        if (board.hasWon(computer)) {
            return WIN - depth;
        }
        if (board.hasWon(human)) {
            return depth - WIN;
        }
        if (board.isFull()) {
            return 0;
        }

        int best = computerTurn ? Integer.MIN_VALUE : Integer.MAX_VALUE;

        for (int cell : board.freeCells()) {

            board.place(cell, computerTurn ? computer : human);
            int score = minimax(board, depth + 1, !computerTurn);
            board.clear(cell);

            best = computerTurn ? Math.max(best, score) : Math.min(best, score);
        }

        return best;
    }
}
