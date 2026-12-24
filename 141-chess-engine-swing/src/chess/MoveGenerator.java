// 141-MoveGenerator.java
// Author: Furkan Yavuz Genç
// Description: Finds all legal moves.

package chess;

import java.util.Arrays;

public final class MoveGenerator {

    // Directions as {file, rank}. The first four are for rooks, the last four
    // for bishops.
    private static final int[][] LINES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final int[][] JUMPS = {{1, 2}, {2, 1}, {2, -1}, {1, -2}, {-1, -2}, {-2, -1}, {-2, 1}, {-1, 2}};

    // More than 218 legal moves are not possible in any position.
    private static final int MAX_MOVES = 256;

    // The targets from every square, calculated once: [direction][square][...]
    private static final int[][][] RAYS = new int[8][64][];
    private static final int[][] KNIGHT_TARGETS = new int[64][];

    static {
        for (int square = 0; square < 64; square++) {
            for (int d = 0; d < 8; d++) {
                RAYS[d][square] = targets(square, new int[][]{LINES[d]}, 7);
            }
            KNIGHT_TARGETS[square] = targets(square, JUMPS, 1);
        }
    }

    private static int[] targets(int square, int[][] directions, int maxSteps) {
        int[] result = new int[8];
        int count = 0;
        for (int[] direction : directions) {
            int file = square % 8 + direction[0];
            int rank = square / 8 + direction[1];
            for (int step = 0; step < maxSteps && file >= 0 && file < 8 && rank >= 0 && rank < 8; step++) {
                result[count++] = rank * 8 + file;
                file += direction[0];
                rank += direction[1];
            }
        }
        return Arrays.copyOf(result, count);
    }

    private final Board board;
    private final boolean capturesOnly;
    private final int[] moves = new int[MAX_MOVES];
    private int count;

    private MoveGenerator(Board board, boolean capturesOnly) {
        this.board = board;
        this.capturesOnly = capturesOnly;
    }

    public static int[] legalMoves(Board board) {
        return generate(board, false);
    }

    // Captures and promotions
    public static int[] legalCaptures(Board board) {
        return generate(board, true);
    }

    // First find all moves that fit to the pieces. Then make each of them and
    // look if the own king could be captured.
    private static int[] generate(Board board, boolean capturesOnly) {

        MoveGenerator generator = new MoveGenerator(board, capturesOnly);
        generator.findMoves();

        int side = board.side();
        int legal = 0;

        for (int i = 0; i < generator.count; i++) {
            int move = generator.moves[i];
            board.make(move);
            if (!isAttacked(board, board.king(side), -side)) {
                generator.moves[legal++] = move;
            }
            board.undo();
        }

        return Arrays.copyOf(generator.moves, legal);
    }

    private void findMoves() {
        for (int square = 0; square < 64; square++) {
            switch (board.piece(square) * board.side()) {
                case Piece.PAWN -> pawnMoves(square);
                case Piece.KNIGHT -> {
                    for (int target : KNIGHT_TARGETS[square]) {
                        add(square, target);
                    }
                }
                case Piece.BISHOP -> lines(square, 4, 8);
                case Piece.ROOK -> lines(square, 0, 4);
                case Piece.QUEEN -> lines(square, 0, 8);
                case Piece.KING -> kingMoves(square);
                default -> {
                    // Empty, or a piece of the opponent
                }
            }
        }
    }

    // Returns false if the line ends here.
    private boolean add(int from, int to) {
        int target = board.piece(to) * board.side();
        if (target < 0 || target == 0 && !capturesOnly) {
            moves[count++] = Move.of(from, to, 0);
        }
        return target == 0;
    }

    private void lines(int from, int firstDirection, int endDirection) {
        for (int d = firstDirection; d < endDirection; d++) {
            for (int target : RAYS[d][from]) {
                if (!add(from, target)) {
                    break;
                }
            }
        }
    }

    private void pawnMoves(int from) {

        int side = board.side();
        int forward = from + 8 * side;
        int file = from % 8;
        boolean promotes = forward / 8 == (side == 1 ? 7 : 0);

        if (board.piece(forward) == 0 && (!capturesOnly || promotes)) {
            addPawnMove(from, forward, promotes);
            boolean onStart = from / 8 == (side == 1 ? 1 : 6);
            if (onStart && !capturesOnly && board.piece(forward + 8 * side) == 0) {
                addPawnMove(from, forward + 8 * side, false);
            }
        }

        if (file > 0 && canCapture(forward - 1)) {
            addPawnMove(from, forward - 1, promotes);
        }
        if (file < 7 && canCapture(forward + 1)) {
            addPawnMove(from, forward + 1, promotes);
        }
    }

    private boolean canCapture(int target) {
        return board.piece(target) * board.side() < 0 || target == board.enPassant();
    }

    private void addPawnMove(int from, int to, boolean promotes) {
        if (!promotes) {
            moves[count++] = Move.of(from, to, 0);
            return;
        }
        for (int type = Piece.QUEEN; type >= Piece.KNIGHT; type--) {
            moves[count++] = Move.of(from, to, type);
        }
    }

    private void kingMoves(int from) {

        for (int d = 0; d < 8; d++) {
            if (RAYS[d][from].length > 0) {
                add(from, RAYS[d][from][0]);
            }
        }

        if (capturesOnly) {
            return;
        }

        boolean white = board.side() == 1;
        int rights = board.castling();

        if ((rights & (white ? Board.WHITE_SHORT : Board.BLACK_SHORT)) != 0) {
            castle(from, 1, 2);
        }
        if ((rights & (white ? Board.WHITE_LONG : Board.BLACK_LONG)) != 0) {
            castle(from, -1, 3);
        }
    }

    // The king must not be in check and must not cross an attacked square. The
    // target square is checked like every other move.
    private void castle(int king, int direction, int emptySquares) {
        for (int i = 1; i <= emptySquares; i++) {
            if (board.piece(king + i * direction) != 0) {
                return;
            }
        }
        if (!isAttacked(board, king, -board.side()) && !isAttacked(board, king + direction, -board.side())) {
            moves[count++] = Move.of(king, king + 2 * direction, 0);
        }
    }

    // Could a piece of this color capture on the square?
    static boolean isAttacked(Board board, int square, int color) {

        int file = square % 8;
        int pawnRank = square / 8 - color;

        if (pawnRank >= 0 && pawnRank < 8) {
            if (file > 0 && board.piece(pawnRank * 8 + file - 1) == color * Piece.PAWN
                    || file < 7 && board.piece(pawnRank * 8 + file + 1) == color * Piece.PAWN) {
                return true;
            }
        }

        for (int target : KNIGHT_TARGETS[square]) {
            if (board.piece(target) == color * Piece.KNIGHT) {
                return true;
            }
        }

        for (int d = 0; d < 8; d++) {
            int[] ray = RAYS[d][square];
            for (int i = 0; i < ray.length; i++) {
                int piece = board.piece(ray[i]) * color;
                if (piece == 0) {
                    continue;
                }
                if (piece == Piece.QUEEN || piece == (d < 4 ? Piece.ROOK : Piece.BISHOP)
                        || i == 0 && piece == Piece.KING) {
                    return true;
                }
                break;
            }
        }

        return false;
    }

    // Counts all positions after some moves. The correct numbers are known, so
    // this is the best test for the rules.
    public static long perft(Board board, int depth) {
        if (depth == 0) {
            return 1;
        }
        int[] all = legalMoves(board);
        if (depth == 1) {
            return all.length;
        }
        long sum = 0;
        for (int move : all) {
            board.make(move);
            sum += perft(board, depth - 1);
            board.undo();
        }
        return sum;
    }
}
