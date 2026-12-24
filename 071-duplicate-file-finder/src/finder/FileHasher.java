// 071-FileHasher.java
// Author: Furkan Yavuz Genç
// Description: Calculates SHA-256 fingerprints of files, either of the first
// bytes or of the complete content.

package finder;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

final class FileHasher {

    static final int QUICK_BYTES = 4096;

    private FileHasher() {
    }

    // The beginning is enough to separate most different files quickly.
    static String quickHash(Path file) throws IOException {

        try (InputStream input = Files.newInputStream(file)) {
            return format(sha256().digest(input.readNBytes(QUICK_BYTES)));
        }
    }

    // Read the file in blocks, so that its size does not matter.
    static String fullHash(Path file) throws IOException {

        MessageDigest digest = sha256();
        byte[] buffer = new byte[64 * 1024];

        try (InputStream input = Files.newInputStream(file)) {

            int count;

            while ((count = input.read(buffer)) != -1) {
                digest.update(buffer, 0, count);
            }
        }

        return format(digest.digest());
    }

    private static MessageDigest sha256() {

        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            // Every Java version must support SHA-256.
            throw new IllegalStateException(e);
        }
    }

    private static String format(byte[] hash) {
        return HexFormat.of().formatHex(hash);
    }
}
