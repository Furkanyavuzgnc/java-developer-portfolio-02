// 140-Hash.java
// Author: Furkan Yavuz Genç
// Description: SHA-256 for blocks and transactions.

package chain;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class Hash {

    private Hash() {
    }

    // The length is written before each part. Without it, "ab" + "c" and
    // "a" + "bc" would have the same hash.
    public static String of(Object... parts) {
        MessageDigest digest = newDigest();
        for (Object part : parts) {
            byte[] bytes = part.toString().getBytes(StandardCharsets.UTF_8);
            digest.update(ByteBuffer.allocate(4).putInt(bytes.length).flip());
            digest.update(bytes);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    // Every zero bit at the start doubles the average work.
    static int leadingZeroBits(String hash) {
        int bits = 0;
        for (char c : hash.toCharArray()) {
            int digit = Character.digit(c, 16);
            if (digit != 0) {
                return bits + Integer.numberOfLeadingZeros(digit) - 28;
            }
            bits += 4;
        }
        return bits;
    }

    private static MessageDigest newDigest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
