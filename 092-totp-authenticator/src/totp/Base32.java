// 092-Base32.java
// Author: Furkan Yavuz Genç
// Description: Encodes bytes as letters and digits that are easy to type.
// Authenticator apps use this format for secrets.

package totp;

import java.io.ByteArrayOutputStream;
import java.util.Locale;

public final class Base32 {

    // The digits 0, 1 and 8 are missing because they look like O, I and B.
    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    private Base32() {
    }

    public static String encode(byte[] data) {

        StringBuilder text = new StringBuilder();
        int buffer = 0;
        int bits = 0;

        for (byte value : data) {

            buffer = (buffer << 8) | (value & 0xFF);
            bits += 8;

            // Every letter stores five bits.
            while (bits >= 5) {
                bits -= 5;
                text.append(ALPHABET.charAt((buffer >> bits) & 31));
            }
        }

        if (bits > 0) {
            text.append(ALPHABET.charAt((buffer << (5 - bits)) & 31));
        }

        return text.toString();
    }

    // Spaces, hyphens and padding are ignored, small letters are accepted.
    public static byte[] decode(String text) {

        String clean = text.toUpperCase(Locale.ROOT).replaceAll("[\\s=-]", "");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        int buffer = 0;
        int bits = 0;

        for (char symbol : clean.toCharArray()) {

            int value = ALPHABET.indexOf(symbol);

            if (value < 0) {
                throw new IllegalArgumentException("The secret contains the invalid character '" + symbol + "'.");
            }

            buffer = (buffer << 5) | value;
            bits += 5;

            if (bits >= 8) {
                bits -= 8;
                bytes.write(buffer >> bits);
            }
        }

        return bytes.toByteArray();
    }
}
