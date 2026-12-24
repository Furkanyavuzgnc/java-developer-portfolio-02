// 120-ContentStore.java
// Author: Furkan Yavuz Genç
// Description: Stores the bytes of the files. The names on the disk are
// created by the program and never by the user.

package storage.content;

import org.springframework.stereotype.Component;
import storage.StorageProperties;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/*
 * Every file is stored under the SHA-256 value of its content. The same content
 * therefore needs space only once, no matter how often it is uploaded. Because
 * the name consists only of hexadecimal digits, a user can never choose the
 * place on the disk.
 */
@Component
public class ContentStore {

    public record StoredContent(String hash, long size) {
    }

    private final Path folder;

    public ContentStore(StorageProperties properties) throws IOException {
        folder = properties.folder().toAbsolutePath().normalize();
        Files.createDirectories(folder);
    }

    // The hash is calculated while writing, so the file never has to fit into
    // memory. A half written file never gets its final name.
    public StoredContent save(InputStream input) throws IOException {

        MessageDigest digest = sha256();
        Path temporary = Files.createTempFile(folder, "upload", ".tmp");

        try {
            long size;

            try (DigestInputStream source = new DigestInputStream(input, digest);
                 OutputStream target = Files.newOutputStream(temporary)) {
                size = source.transferTo(target);
            }

            String hash = HexFormat.of().formatHex(digest.digest());
            Path target = path(hash);
            Files.createDirectories(target.getParent());
            move(temporary, target);
            return new StoredContent(hash, size);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void move(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            // Windows does not replace a file that is being downloaded. The
            // existing one has the same content, so nothing is lost.
            if (!Files.exists(target)) {
                throw e;
            }
        }
    }

    public Path path(String hash) {

        if (!hash.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("This is not a SHA-256 value.");
        }

        // Sub folders avoid a single folder with a million files.
        return folder.resolve(hash.substring(0, 2)).resolve(hash);
    }

    public void delete(String hash) throws IOException {
        Files.deleteIfExists(path(hash));
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
