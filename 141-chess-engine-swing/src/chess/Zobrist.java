// 141-Zobrist.java
// Author: Furkan Yavuz Genç
// Description: Random numbers that give every position its own hash value.

package chess;

import java.util.Random;

/*
 * The hash is the XOR of the numbers of all pieces on their squares. After a
 * move, only the changed parts must be calculated: XOR removes a number exactly
 * like it adds it.
 */
final class Zobrist {

    // [piece + 6][square]
    static final long[][] PIECES = new long[13][64];
    static final long[] CASTLING = new long[16];
    static final long[] EN_PASSANT = new long[8];
    static final long BLACK_TO_MOVE;

    static {
        // A fixed seed, so mistakes can be repeated.
        Random random = new Random(141);
        for (long[] squares : PIECES) {
            for (int i = 0; i < 64; i++) {
                squares[i] = random.nextLong();
            }
        }
        for (int i = 0; i < 16; i++) {
            CASTLING[i] = random.nextLong();
        }
        for (int i = 0; i < 8; i++) {
            EN_PASSANT[i] = random.nextLong();
        }
        BLACK_TO_MOVE = random.nextLong();
    }

    private Zobrist() {
    }
}
