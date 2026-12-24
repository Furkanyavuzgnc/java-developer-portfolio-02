// 141-Piece.java
// Author: Furkan Yavuz Genç
// Description: Numbers for the pieces: positive for White, negative for
// Black, 0 for an empty square.

package chess;

public final class Piece {

    public static final int EMPTY = 0;
    public static final int PAWN = 1;
    public static final int KNIGHT = 2;
    public static final int BISHOP = 3;
    public static final int ROOK = 4;
    public static final int QUEEN = 5;
    public static final int KING = 6;

    private static final String LETTERS = " PNBRQK";

    private Piece() {
    }

    // 'P' = white pawn, 'p' = black pawn
    static char letter(int piece) {
        char letter = LETTERS.charAt(Math.abs(piece));
        return piece < 0 ? Character.toLowerCase(letter) : letter;
    }

    static int fromLetter(char letter) {
        int type = LETTERS.indexOf(Character.toUpperCase(letter));
        if (type <= 0) {
            throw new IllegalArgumentException("Unknown piece: " + letter);
        }
        return Character.isLowerCase(letter) ? -type : type;
    }
}
