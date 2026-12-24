// 101-CanonicalCode.java
// Author: Furkan Yavuz Genç
// Description: Creates the codes from their lengths. Therefore the file only
// has to store the lengths and not the whole tree.

package huffman;

import java.io.IOException;

final class CanonicalCode {

    static final int MAX_LENGTH = 62;

    private final int[] lengths;
    private final long[] codes;

    // For decoding: all symbols sorted by code length and value.
    private final int[] symbols;
    private final int[] countOfLength = new int[MAX_LENGTH + 1];

    CanonicalCode(int[] lengths) throws IOException {

        this.lengths = lengths.clone();
        codes = new long[lengths.length];

        int used = 0;

        for (int length : lengths) {
            if (length < 0 || length > MAX_LENGTH) {
                throw new IOException("The code table is damaged.");
            }
            if (length > 0) {
                countOfLength[length]++;
                used++;
            }
        }

        // Codes with the same length follow each other. When the length grows,
        // a zero is added at the end.
        long code = 0;
        symbols = new int[used];
        int index = 0;

        for (int length = 1; length <= MAX_LENGTH; length++) {
            code <<= 1;
            for (int symbol = 0; symbol < lengths.length; symbol++) {
                if (lengths[symbol] == length) {
                    if (code >= 1L << length) {
                        throw new IOException("The code table is damaged.");
                    }
                    codes[symbol] = code++;
                    symbols[index++] = symbol;
                }
            }
        }
    }

    void write(int symbol, BitOutput output) throws IOException {
        output.write(codes[symbol], lengths[symbol]);
    }

    // Read bits until they form a valid code. Because the codes of one length
    // are consecutive, comparing with the first code is enough.
    int read(BitInput input) throws IOException {

        long code = 0;
        long first = 0;
        int index = 0;

        for (int length = 1; length <= MAX_LENGTH; length++) {

            code = (code << 1) | input.read();
            first <<= 1;
            int count = countOfLength[length];

            if (code - first < count) {
                return symbols[index + (int) (code - first)];
            }

            index += count;
            first += count;
        }

        throw new IOException("The compressed data is damaged.");
    }

    // The code as text, for example "0110".
    String codeOf(int symbol) {

        StringBuilder text = new StringBuilder();

        for (int i = lengths[symbol] - 1; i >= 0; i--) {
            text.append((codes[symbol] >> i) & 1);
        }

        return text.toString();
    }
}
