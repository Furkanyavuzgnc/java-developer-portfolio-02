// 121-Hash.java
// Author: Furkan Yavuz Genç
// Description: Calculates the positions of a value with a 128-bit
// MurmurHash3.

package bloom;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/*
 * A filter with 7 hash functions does not need 7 calculations. Two independent
 * numbers a and b are enough: a, a + b, a + 2b, ... (Kirsch and Mitzenmacher).
 */
final class Hash {

    private static final long C1 = 0x87c37b91114253d5L;
    private static final long C2 = 0x4cf5ad432745937fL;

    private final long first;
    private final long second;

    private Hash(long first, long second) {
        this.first = first;
        this.second = second;
    }

    long position(int number, long size) {
        // Remove the sign, then map the value into the range.
        return (first + number * second & Long.MAX_VALUE) % size;
    }

    // MurmurHash3 x64 128 by Austin Appleby (public domain)
    static Hash of(byte[] data) {

        ByteBuffer buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        long h1 = 0;
        long h2 = 0;

        while (buffer.remaining() >= 16) {

            h1 ^= mixFirst(buffer.getLong());
            h1 = (Long.rotateLeft(h1, 27) + h2) * 5 + 0x52dce729;

            h2 ^= mixSecond(buffer.getLong());
            h2 = (Long.rotateLeft(h2, 31) + h1) * 5 + 0x38495ab5;
        }

        // The last 0 to 15 bytes are filled up with zeros.
        byte[] rest = new byte[16];
        buffer.get(rest, 0, buffer.remaining());
        ByteBuffer tail = ByteBuffer.wrap(rest).order(ByteOrder.LITTLE_ENDIAN);
        h1 ^= mixFirst(tail.getLong());
        h2 ^= mixSecond(tail.getLong());

        h1 ^= data.length;
        h2 ^= data.length;
        h1 += h2;
        h2 += h1;
        h1 = finish(h1);
        h2 = finish(h2);
        h1 += h2;
        h2 += h1;

        return new Hash(h1, h2);
    }

    private static long mixFirst(long k) {
        return Long.rotateLeft(k * C1, 31) * C2;
    }

    private static long mixSecond(long k) {
        return Long.rotateLeft(k * C2, 33) * C1;
    }

    private static long finish(long k) {
        k ^= k >>> 33;
        k *= 0xff51afd7ed558ccdL;
        k ^= k >>> 33;
        k *= 0xc4ceb9fe1a85ec53L;
        return k ^ k >>> 33;
    }

    long first() {
        return first;
    }

    long second() {
        return second;
    }
}
