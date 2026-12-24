// 102-ChunkedCipher.java
// Author: Furkan Yavuz Genç
// Description: Encrypts large files in blocks of 64 KB, so that a file never
// has to fit into memory.

package vault;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;

final class ChunkedCipher {

    static final int CHUNK = 64 * 1024;

    private static final byte[] NO_CONTEXT = {};

    private ChunkedCipher() {
    }

    static long encrypt(byte[] fileKey, InputStream input, OutputStream output) throws IOException {

        byte[] current = input.readNBytes(CHUNK);
        long total = 0;

        for (long number = 0; ; number++) {

            // Read one block ahead to know which block is the last one.
            byte[] next = current.length < CHUNK ? new byte[0] : input.readNBytes(CHUNK);
            boolean last = next.length == 0;

            output.write(Crypto.encrypt(fileKey, nonce(number, last), current, current.length, NO_CONTEXT));
            total += current.length;

            if (last) {
                return total;
            }

            current = next;
        }
    }

    static void decrypt(byte[] fileKey, InputStream input, OutputStream output) throws IOException {

        int size = CHUNK + Crypto.TAG_BYTES;
        byte[] current = input.readNBytes(size);

        for (long number = 0; ; number++) {

            byte[] next = current.length < size ? new byte[0] : input.readNBytes(size);
            boolean last = next.length == 0;
            byte[] plain = Crypto.decrypt(fileKey, nonce(number, last), current, current.length, NO_CONTEXT);

            if (plain == null) {
                throw new VaultException("The encrypted file is damaged or was changed.");
            }

            output.write(plain);

            if (last) {
                return;
            }

            current = next;
        }
    }

    // A nonce must never be used twice with the same key. Every file has its
    // own random key, so simply counting is safe. The number also prevents
    // exchanging blocks, and the mark for the last block prevents cutting.
    private static byte[] nonce(long number, boolean last) {
        return ByteBuffer.allocate(Crypto.NONCE_BYTES).putInt(last ? 1 : 0).putLong(number).array();
    }
}
