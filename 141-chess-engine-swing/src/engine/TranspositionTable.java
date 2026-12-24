// 141-TranspositionTable.java
// Author: Furkan Yavuz Genç
// Description: Remembers results, because the same position is often reached
// in different ways.

package engine;

final class TranspositionTable {

    static final int EXACT = 0;
    // The real value is at least this high.
    static final int LOWER = 1;
    // The real value is at most this high.
    static final int UPPER = 2;

    private static final int SIZE = 1 << 20;

    private final long[] keys = new long[SIZE];
    // score (16 bits), move (16 bits), depth (8 bits), kind (2 bits)
    private final long[] entries = new long[SIZE];

    // Returns 0 if nothing is known. All bits of the hash are compared, because
    // different positions can have the same place.
    long find(long hash) {
        int index = (int) hash & SIZE - 1;
        return keys[index] == hash ? entries[index] : 0;
    }

    void store(long hash, int depth, int score, int kind, int move) {
        int index = (int) hash & SIZE - 1;
        keys[index] = hash;
        // Bit 60 distinguishes an entry from "nothing is known".
        entries[index] = 1L << 60 | score & 0xFFFFL | (move & 0xFFFFL) << 16 | (depth & 0xFFL) << 32
                | (long) kind << 40;
    }

    static int score(long entry) {
        return (short) entry;
    }

    static int move(long entry) {
        return (int) (entry >> 16) & 0xFFFF;
    }

    static int depth(long entry) {
        return (int) (entry >> 32) & 0xFF;
    }

    static int kind(long entry) {
        return (int) (entry >> 40) & 3;
    }
}
