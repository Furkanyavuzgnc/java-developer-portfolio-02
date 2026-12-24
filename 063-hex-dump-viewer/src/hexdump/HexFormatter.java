// 063-HexFormatter.java
// Author: Furkan Yavuz Genç
// Description: Formats bytes as classic hex dump lines with an offset, hex
// values and readable characters.

package hexdump;

public final class HexFormatter {

    public static final int BYTES_PER_LINE = 16;

    private static final char[] HEX = "0123456789ABCDEF".toCharArray();

    private HexFormatter() {
    }

    // Format up to 16 bytes, for example "00000010  48 65 6C 6C 6F ...  |Hello|".
    public static String formatLine(long offset, byte[] data, int length) {

        StringBuilder hex = new StringBuilder();
        StringBuilder text = new StringBuilder();

        for (int i = 0; i < BYTES_PER_LINE; i++) {

            // An extra space separates the line into two groups of eight.
            if (i == BYTES_PER_LINE / 2) {
                hex.append(' ');
            }

            if (i < length) {
                hex.append(toHex(data[i])).append(' ');
                text.append(toPrintable(data[i]));
            } else {
                hex.append("   ");
            }
        }

        return String.format("%08X  %s |%s|", offset, hex, text);
    }

    // Java bytes are signed (-128 to 127), so the upper and lower
    // four bits are read with masks to get values from 0 to 15.
    public static String toHex(byte value) {
        return "" + HEX[(value >> 4) & 0x0F] + HEX[value & 0x0F];
    }

    // Control characters would destroy the layout, so they become dots.
    private static char toPrintable(byte value) {
        return value >= 0x20 && value < 0x7F ? (char) value : '.';
    }

    // Read a search pattern such as "50 4B 03 04".
    public static byte[] parseHex(String text) {

        String digits = text.replaceAll("\\s+", "");

        if (digits.isEmpty() || digits.length() % 2 != 0 || !digits.matches("[0-9A-Fa-f]+")) {
            throw new IllegalArgumentException("Please enter pairs of hex digits, for example 0D 0A.");
        }

        byte[] bytes = new byte[digits.length() / 2];

        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) Integer.parseInt(digits.substring(2 * i, 2 * i + 2), 16);
        }

        return bytes;
    }
}
