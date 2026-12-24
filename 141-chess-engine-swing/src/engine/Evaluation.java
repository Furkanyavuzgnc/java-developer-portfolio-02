// 141-Evaluation.java
// Author: Furkan Yavuz Genç
// Description: Estimates who is better, without looking ahead. The unit is
// 1/100 of a pawn.

package engine;

import chess.Board;
import chess.Piece;

final class Evaluation {

    static final int[] VALUES = {0, 100, 320, 330, 500, 900, 0};

    // Bonus for good squares, seen from White with rank 8 at the top.
    private static final int[][] SQUARES = {
            {},
            {   // Pawns: go forward and control the center.
                    0, 0, 0, 0, 0, 0, 0, 0,
                    50, 50, 50, 50, 50, 50, 50, 50,
                    10, 10, 20, 30, 30, 20, 10, 10,
                    5, 5, 10, 25, 25, 10, 5, 5,
                    0, 0, 0, 20, 20, 0, 0, 0,
                    5, -5, -10, 0, 0, -10, -5, 5,
                    5, 10, 10, -20, -20, 10, 10, 5,
                    0, 0, 0, 0, 0, 0, 0, 0},
            {   // Knights: bad at the border
                    -50, -40, -30, -30, -30, -30, -40, -50,
                    -40, -20, 0, 0, 0, 0, -20, -40,
                    -30, 0, 10, 15, 15, 10, 0, -30,
                    -30, 5, 15, 20, 20, 15, 5, -30,
                    -30, 0, 15, 20, 20, 15, 0, -30,
                    -30, 5, 10, 15, 15, 10, 5, -30,
                    -40, -20, 0, 5, 5, 0, -20, -40,
                    -50, -40, -30, -30, -30, -30, -40, -50},
            {   // Bishops
                    -20, -10, -10, -10, -10, -10, -10, -20,
                    -10, 0, 0, 0, 0, 0, 0, -10,
                    -10, 0, 5, 10, 10, 5, 0, -10,
                    -10, 5, 5, 10, 10, 5, 5, -10,
                    -10, 0, 10, 10, 10, 10, 0, -10,
                    -10, 10, 10, 10, 10, 10, 10, -10,
                    -10, 5, 0, 0, 0, 0, 5, -10,
                    -20, -10, -10, -10, -10, -10, -10, -20},
            {   // Rooks: strong on the seventh rank
                    0, 0, 0, 0, 0, 0, 0, 0,
                    5, 10, 10, 10, 10, 10, 10, 5,
                    -5, 0, 0, 0, 0, 0, 0, -5,
                    -5, 0, 0, 0, 0, 0, 0, -5,
                    -5, 0, 0, 0, 0, 0, 0, -5,
                    -5, 0, 0, 0, 0, 0, 0, -5,
                    -5, 0, 0, 0, 0, 0, 0, -5,
                    0, 0, 0, 5, 5, 0, 0, 0},
            {   // Queens
                    -20, -10, -10, -5, -5, -10, -10, -20,
                    -10, 0, 0, 0, 0, 0, 0, -10,
                    -10, 0, 5, 5, 5, 5, 0, -10,
                    -5, 0, 5, 5, 5, 5, 0, -5,
                    0, 0, 5, 5, 5, 5, 0, -5,
                    -10, 5, 5, 5, 5, 5, 0, -10,
                    -10, 0, 5, 0, 0, 0, 0, -10,
                    -20, -10, -10, -5, -5, -10, -10, -20},
            {   // King in the opening: hide behind the pawns.
                    -30, -40, -40, -50, -50, -40, -40, -30,
                    -30, -40, -40, -50, -50, -40, -40, -30,
                    -30, -40, -40, -50, -50, -40, -40, -30,
                    -30, -40, -40, -50, -50, -40, -40, -30,
                    -20, -30, -30, -40, -40, -30, -30, -20,
                    -10, -20, -20, -20, -20, -20, -20, -10,
                    20, 20, 0, 0, 0, 0, 20, 20,
                    20, 30, 10, 0, 0, 10, 30, 20}};

    // King in the endgame: go to the center and help.
    private static final int[] KING_ENDGAME = {
            -50, -40, -30, -20, -20, -30, -40, -50,
            -30, -20, -10, 0, 0, -10, -20, -30,
            -30, -10, 20, 30, 30, 20, -10, -30,
            -30, -10, 30, 40, 40, 30, -10, -30,
            -30, -10, 30, 40, 40, 30, -10, -30,
            -30, -10, 20, 30, 30, 20, -10, -30,
            -30, -30, 0, 0, 0, 0, -30, -30,
            -50, -30, -30, -30, -30, -30, -30, -50};

    // Both sides without pawns and kings at the start of a game
    private static final int FULL_MATERIAL = 6400;

    private Evaluation() {
    }

    // Positive: the side that has to move is better.
    static int of(Board board) {

        int score = 0;
        int material = 0;
        int[] bishops = new int[2];

        for (int square = 0; square < 64; square++) {

            int piece = board.piece(square);

            if (piece == 0) {
                continue;
            }

            int type = Math.abs(piece);
            int color = Integer.signum(piece);
            material += type == Piece.PAWN ? 0 : VALUES[type];

            if (type == Piece.BISHOP) {
                bishops[color > 0 ? 0 : 1]++;
            }
            if (type != Piece.KING) {
                score += color * (VALUES[type] + SQUARES[type][index(square, color)]);
            }
        }

        // The importance of the endgame grows slowly. A sudden change would
        // lead to strange moves.
        int opening = Math.min(material, FULL_MATERIAL);
        for (int color = -1; color <= 1; color += 2) {
            int index = index(board.king(color), color);
            score += color * (SQUARES[Piece.KING][index] * opening
                    + KING_ENDGAME[index] * (FULL_MATERIAL - opening)) / FULL_MATERIAL;
        }

        // Two bishops control squares of both colors.
        score += (bishops[0] >= 2 ? 30 : 0) - (bishops[1] >= 2 ? 30 : 0);
        return score * board.side();
    }

    // The tables start with a8. For Black they are turned upside down.
    private static int index(int square, int color) {
        return color > 0 ? square ^ 56 : square;
    }
}
