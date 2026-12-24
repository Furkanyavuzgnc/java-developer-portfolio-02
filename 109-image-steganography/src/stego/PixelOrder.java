// 109-PixelOrder.java
// Author: Furkan Yavuz Genç
// Description: Visits all color values of an image in an order that depends
// on a key.

package stego;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/*
 * Without a key, the message would always start in the upper left corner. This
 * class calculates a permutation of the numbers 0 to size - 1 without storing
 * it in memory. A Feistel network can always be reversed, so two inputs never
 * have the same output.
 *
 * The key makes the message harder to find, but it is not an encryption.
 */
final class PixelOrder {

    private static final int ROUNDS = 6;

    private final long size;
    private final int halfBits;
    private final int[] roundKeys = new int[ROUNDS];

    PixelOrder(String key, long size) {

        this.size = size;

        // The network works with 2 * halfBits bits, enough for all positions.
        int bits = 64 - Long.numberOfLeadingZeros(Math.max(1, size - 1));
        this.halfBits = Math.max(1, (bits + 1) / 2);

        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
            for (int i = 0; i < ROUNDS; i++) {
                roundKeys[i] = HexFormat.fromHexDigits(HexFormat.of().formatHex(hash, i * 4, i * 4 + 4));
            }
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    // The result can be too large, because the network only knows powers of
    // two. Then it is simply used again until the result fits.
    long position(long index) {

        long value = index;

        do {
            value = permute(value);
        } while (value >= size);

        return value;
    }

    private long permute(long value) {

        long mask = (1L << halfBits) - 1;
        long left = value >>> halfBits;
        long right = value & mask;

        for (int key : roundKeys) {
            long next = left ^ mix(right, key) & mask;
            left = right;
            right = next;
        }

        return left << halfBits | right;
    }

    // Spreads every bit of the input over the whole result.
    private static long mix(long value, int key) {
        long hash = (value + key) * 0x9E3779B97F4A7C15L;
        hash ^= hash >>> 32;
        hash *= 0xD6E8FEB86659FD93L;
        return hash ^ hash >>> 29;
    }
}
