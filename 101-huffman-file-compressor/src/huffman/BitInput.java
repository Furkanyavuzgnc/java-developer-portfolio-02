// 101-BitInput.java
// Author: Furkan Yavuz Genç
// Description: Reads single bits from a stream.

package huffman;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;

class BitInput {

    private final InputStream input;
    private int buffer;
    private int count;

    BitInput(InputStream input) {
        this.input = input;
    }

    int read() throws IOException {

        if (count == 0) {
            buffer = input.read();
            if (buffer < 0) {
                throw new EOFException("The compressed file is incomplete.");
            }
            count = 8;
        }

        count--;
        return (buffer >> count) & 1;
    }
}
