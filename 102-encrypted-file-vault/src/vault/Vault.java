// 102-Vault.java
// Author: Furkan Yavuz Genç
// Description: A folder with encrypted files, an encrypted index and a
// header with the protected master key.

package vault;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

public final class Vault implements AutoCloseable {

    public static final int MIN_PASSWORD_LENGTH = 10;

    private static final int MAGIC = 0x56414C54;
    private static final int SALT_BYTES = 16;
    private static final int ITERATIONS = 600_000;
    private static final int MAX_ITERATIONS = 10_000_000;
    private static final byte[] INDEX_CONTEXT = "vault-index".getBytes();

    private final Path folder;
    private final byte[] masterKey;
    private final Map<String, VaultEntry> entries = new TreeMap<>();

    private Vault(Path folder, byte[] masterKey) {
        this.folder = folder;
        this.masterKey = masterKey;
    }

    public static boolean exists(Path folder) {
        return Files.exists(folder.resolve("vault.header"));
    }

    public static Vault create(Path folder, char[] password) throws IOException {

        requireGoodPassword(password);

        if (exists(folder)) {
            throw new VaultException("There is already a vault in this folder.");
        }

        Files.createDirectories(folder);
        Vault vault = new Vault(folder, Crypto.randomBytes(Crypto.KEY_BYTES));
        vault.saveIndex();
        vault.saveHeader(password);
        return vault;
    }

    public static Vault open(Path folder, char[] password) throws IOException {

        if (!exists(folder)) {
            throw new VaultException("There is no vault in this folder.");
        }

        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(
                Files.readAllBytes(folder.resolve("vault.header"))))) {

            if (input.readInt() != MAGIC) {
                throw new VaultException("The header of the vault is damaged.");
            }

            int iterations = input.readInt();

            // A manipulated header must not keep the program busy for hours.
            if (iterations < 1 || iterations > MAX_ITERATIONS) {
                throw new VaultException("The header of the vault is damaged.");
            }

            byte[] salt = input.readNBytes(SALT_BYTES);
            byte[] sealedKey = input.readAllBytes();
            byte[] passwordKey = Crypto.keyFromPassword(password, salt, iterations);
            byte[] masterKey = Crypto.open(passwordKey, sealedKey, salt);
            Arrays.fill(passwordKey, (byte) 0);

            if (masterKey == null) {
                throw new VaultException("The password is wrong or the header is damaged.");
            }

            Vault vault = new Vault(folder, masterKey);
            vault.loadIndex();
            return vault;
        }
    }

    private static void requireGoodPassword(char[] password) throws VaultException {
        if (password.length < MIN_PASSWORD_LENGTH) {
            throw new VaultException("The password must have at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
    }

    // The password only protects the master key. Changing it is fast, because
    // the files do not have to be encrypted again.
    private void saveHeader(char[] password) throws IOException {

        byte[] salt = Crypto.randomBytes(SALT_BYTES);
        byte[] passwordKey = Crypto.keyFromPassword(password, salt, ITERATIONS);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        try (DataOutputStream output = new DataOutputStream(bytes)) {
            output.writeInt(MAGIC);
            output.writeInt(ITERATIONS);
            output.write(salt);
            output.write(Crypto.seal(passwordKey, masterKey, salt));
        }

        Arrays.fill(passwordKey, (byte) 0);
        replace(folder.resolve("vault.header"), bytes.toByteArray());
    }

    public void changePassword(char[] newPassword) throws IOException {
        requireGoodPassword(newPassword);
        saveHeader(newPassword);
    }

    private void saveIndex() throws IOException {

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        try (DataOutputStream output = new DataOutputStream(bytes)) {
            output.writeInt(entries.size());
            for (VaultEntry entry : entries.values()) {
                output.writeUTF(entry.name());
                output.writeLong(entry.size());
                output.writeLong(entry.addedAt().toEpochMilli());
                output.writeUTF(entry.storageId());
                output.write(entry.fileKey());
            }
        }

        replace(folder.resolve("vault.index"), Crypto.seal(masterKey, bytes.toByteArray(), INDEX_CONTEXT));
    }

    private void loadIndex() throws IOException {

        byte[] plain = Crypto.open(masterKey, Files.readAllBytes(folder.resolve("vault.index")), INDEX_CONTEXT);

        if (plain == null) {
            throw new VaultException("The index of the vault is damaged.");
        }

        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(plain))) {
            int count = input.readInt();
            for (int i = 0; i < count; i++) {
                VaultEntry entry = new VaultEntry(input.readUTF(), input.readLong(),
                        Instant.ofEpochMilli(input.readLong()), input.readUTF(),
                        input.readNBytes(Crypto.KEY_BYTES));
                entries.put(entry.name(), entry);
            }
        }
    }

    // Write a new file and then replace the old one in a single step. The
    // vault stays readable even when the computer is switched off.
    private void replace(Path file, byte[] content) throws IOException {
        Path temporary = Files.createTempFile(folder, "vault", ".tmp");
        Files.write(temporary, content);
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    // The original file is not deleted.
    public VaultEntry add(Path file) throws IOException {

        String name = file.getFileName().toString();

        if (entries.containsKey(name)) {
            throw new VaultException("The vault already contains a file with the name " + name + ".");
        }

        String storageId = UUID.randomUUID().toString();
        byte[] fileKey = Crypto.randomBytes(Crypto.KEY_BYTES);
        Path target = storage(storageId);
        long size;

        try (InputStream input = new BufferedInputStream(Files.newInputStream(file));
             OutputStream output = new BufferedOutputStream(
                     Files.newOutputStream(target, StandardOpenOption.CREATE_NEW))) {
            size = ChunkedCipher.encrypt(fileKey, input, output);
        } catch (IOException e) {
            Files.deleteIfExists(target);
            throw e;
        }

        VaultEntry entry = new VaultEntry(name, size, Instant.now(), storageId, fileKey);
        entries.put(name, entry);
        saveIndex();
        return entry;
    }

    public void extract(String name, Path target) throws IOException {

        VaultEntry entry = find(name);

        try (InputStream input = new BufferedInputStream(Files.newInputStream(storage(entry.storageId())));
             OutputStream output = new BufferedOutputStream(
                     Files.newOutputStream(target, StandardOpenOption.CREATE_NEW))) {
            ChunkedCipher.decrypt(entry.fileKey(), input, output);
        } catch (VaultException e) {
            // Never leave a file behind that could not be verified.
            Files.deleteIfExists(target);
            throw e;
        }
    }

    // Update the index first. Otherwise it could list a file that is gone.
    public void remove(String name) throws IOException {
        VaultEntry entry = find(name);
        entries.remove(name);
        saveIndex();
        Files.deleteIfExists(storage(entry.storageId()));
    }

    private VaultEntry find(String name) throws VaultException {

        VaultEntry entry = entries.get(name);

        if (entry == null) {
            throw new VaultException("The vault does not contain '" + name + "'.");
        }

        return entry;
    }

    private Path storage(String storageId) {
        return folder.resolve(storageId + ".enc");
    }

    public Collection<VaultEntry> entries() {
        return Collections.unmodifiableCollection(entries.values());
    }

    @Override
    public void close() {
        Arrays.fill(masterKey, (byte) 0);
    }
}
