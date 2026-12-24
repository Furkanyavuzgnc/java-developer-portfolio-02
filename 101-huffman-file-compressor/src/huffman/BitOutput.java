// 101-BitOutput.java
// Author: Furkan Yavuz Genç
// Description: Writes single bits to a stream. Eight bits are collected and
// then written as one byte.

package huffman;

import java.io.IOException;
import java.io.OutputStream;

class BitOutput {

    private final OutputStream output;
    private int buffer;
    private int count;

    BitOutput(OutputStream output) {
        this.output = output;
    }

    // Write the lowest "length" bits of the code, the highest of them first.
    void write(long code, int length) throws IOException {
        for (int i = length - 1; i >= 0; i--) {
            buffer = (buffer << 1) | (int) ((code >> i) & 1);
            if (++count == 8) {
                output.write(buffer);
                buffer = 0;
                count = 0;
            }
        }
    }

    // Fill the last byte with zeros. The reader ignores them, because the
    // number of original bytes is saved in the header.
    void finish() throws IOException {
        if (count > 0) {
            output.write(buffer << (8 - count));
            buffer = 0;
            count = 0;
        }
    }
}
