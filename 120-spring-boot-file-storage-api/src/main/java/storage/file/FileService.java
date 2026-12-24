// 120-FileService.java
// Author: Furkan Yavuz Genç
// Description: Uploads, finds and deletes files and their versions.

package storage.file;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import storage.StorageProperties;
import storage.content.ContentStore;
import storage.content.ContentStore.StoredContent;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.time.Instant;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class FileService {

    // No slashes, no control characters and no dot at the beginning.
    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{N}_()-][\\p{L}\\p{N}_(). -]{0,99}");

    private final FileVersionRepository repository;
    private final ContentStore contents;
    private final StorageProperties properties;
    private final TransactionTemplate transaction;

    public FileService(FileVersionRepository repository, ContentStore contents, StorageProperties properties,
                       TransactionTemplate transaction) {
        this.repository = repository;
        this.contents = contents;
        this.properties = properties;
        this.transaction = transaction;
    }

    /*
     * Changes run one after another. Otherwise an upload could use a content
     * that is just being deleted because nobody needed it before. The slow part
     * of a real upload, the transfer over the network, is already finished when
     * this method is called.
     */
    public synchronized FileVersion upload(String name, InputStream input) throws IOException {

        checkName(name);
        StoredContent content = contents.save(input);
        FileVersion saved;

        try {
            saved = transaction.execute(_ -> {

                List<FileVersion> versions = repository.findByNameOrderByVersionDesc(name);

                // Uploading the same content again does not create a version.
                if (!versions.isEmpty() && versions.getFirst().getHash().equals(content.hash())) {
                    return versions.getFirst();
                }

                int number = versions.isEmpty() ? 1 : versions.getFirst().getVersion() + 1;
                return repository.save(new FileVersion(name, number, content.hash(), content.size(), Instant.now()));
            });
        } catch (RuntimeException e) {
            deleteIfUnused(content.hash());
            throw e;
        }

        deleteOldVersions(name);
        return saved;
    }

    private void deleteOldVersions(String name) throws IOException {
        List<FileVersion> versions = repository.findByNameOrderByVersionDesc(name);
        if (versions.size() > properties.maxVersions()) {
            remove(versions.subList(properties.maxVersions(), versions.size()));
        }
    }

    public synchronized void delete(String name) throws IOException {
        remove(versions(name));
    }

    // First the database, then the disk. If the program stops in between, there
    // is an unused file, which is better than an entry without a file.
    private void remove(List<FileVersion> versions) throws IOException {
        repository.deleteAll(versions);
        for (FileVersion version : versions) {
            deleteIfUnused(version.getHash());
        }
    }

    private void deleteIfUnused(String hash) throws IOException {
        if (!repository.existsByHash(hash)) {
            contents.delete(hash);
        }
    }

    // Bring back an old version as the newest one. The history stays complete.
    public FileVersion restore(String name, int version) {
        FileVersion old = version(name, version);
        try (InputStream input = Files.newInputStream(contents.path(old.getHash()))) {
            return upload(name, input);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public List<FileVersion> newest() {
        return repository.findNewest();
    }

    public List<FileVersion> versions(String name) {

        List<FileVersion> versions = repository.findByNameOrderByVersionDesc(name);

        if (versions.isEmpty()) {
            throw new FileException(HttpStatus.NOT_FOUND, "There is no file with this name.");
        }

        return versions;
    }

    public FileVersion version(String name, int version) {
        return repository.findByNameAndVersion(name, version).orElseThrow(() ->
                new FileException(HttpStatus.NOT_FOUND, "This version does not exist."));
    }

    private static void checkName(String name) {
        if (name == null || !NAME.matcher(name).matches()) {
            throw new FileException(HttpStatus.BAD_REQUEST,
                    "The name may contain 1 to 100 letters, digits, spaces and the characters _ - . ( )");
        }
    }
}
