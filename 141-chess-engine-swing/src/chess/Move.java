// 141-Move.java
// Author: Furkan Yavuz Genç
// Description: A move in a single int. The computer looks at millions of
// moves, so no objects are created.

package chess;

/*
 * bits 0-5: from, bits 6-11: to, bits 12-14: type of the new piece after a
 * promotion. Square 0 is a1, square 7 is h1 and square 63 is h8.
 */
public final class Move {

    public static final int NONE = 0;

    private Move() {
    }

    public static int of(int from, int to, int promotion) {
        return from | to << 6 | promotion << 12;
    }

    public static int from(int move) {
        return move & 63;
    }

    public static int to(int move) {
        return move >> 6 & 63;
    }

    public static int promotion(int move) {
        return move >> 12;
    }

    static String square(int index) {
        return "" + (char) ('a' + index % 8) + (char) ('1' + index / 8);
    }

    // "e2e4" or "e7e8q"
    public static String toText(int move) {
        String text = square(from(move)) + square(to(move));
        return promotion(move) == 0 ? text : text + Piece.letter(-promotion(move));
    }
}
