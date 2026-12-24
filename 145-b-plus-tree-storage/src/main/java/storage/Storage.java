// 145-Storage.java
// Author: Furkan Yavuz Genç
// Description: A sorted map of texts that is stored in a file.

package storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/*
 *   try (Storage storage = Storage.open(Path.of("data.db"))) {
 *       storage.put("ankara", "06");
 *       storage.commit();
 *   }
 *
 * Changes without a commit are lost when closing. If an exception ends the
 * block, half-finished work is therefore never stored.
 */
public final class Storage implements AutoCloseable {

    public record Entry(String key, String value) {
    }

    public record Statistics(long entries, int height, int pages, long diskReads) {
    }

    private final Pager pager;
    private final BPlusTree tree;

    private Storage(Pager pager) {
        this.pager = pager;
        this.tree = new BPlusTree(pager);
    }

    public static Storage open(Path path) throws IOException {
        return new Storage(new Pager(path));
    }

    public synchronized Optional<String> get(String key) throws IOException {
        return text(tree.get(key(key)));
    }

    // Returns the previous value.
    public synchronized Optional<String> put(String key, String value) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > BPlusTree.MAX_VALUE) {
            throw new IllegalArgumentException("A value can have at most " + BPlusTree.MAX_VALUE + " bytes.");
        }
        return text(tree.put(key(key), bytes));
    }

    // Returns the removed value.
    public synchronized Optional<String> remove(String key) throws IOException {
        return text(tree.remove(key(key)));
    }

    // All entries with from <= key < to, but not more than the limit. The order
    // is the order of the UTF-8 bytes. to = null means: until the end.
    public synchronized List<Entry> range(String from, String to, int limit) throws IOException {

        List<Entry> result = new ArrayList<>();
        byte[] end = to == null ? null : to.getBytes(StandardCharsets.UTF_8);

        if (limit > 0) {
            tree.visit(from.getBytes(StandardCharsets.UTF_8), (key, value) -> {
                if (end != null && Arrays.compareUnsigned(key, end) >= 0) {
                    return false;
                }
                result.add(new Entry(new String(key, StandardCharsets.UTF_8),
                        new String(value, StandardCharsets.UTF_8)));
                return result.size() < limit;
            });
        }

        return result;
    }

    public synchronized long size() {
        return pager.entries();
    }

    // Afterwards, all changes are stored safely.
    public synchronized void commit() throws IOException {
        pager.commit();
    }

    // Goes back to the last commit.
    public synchronized void rollback() throws IOException {
        pager.rollback();
    }

    public synchronized Statistics statistics() throws IOException {
        return new Statistics(pager.entries(), tree.height(), pager.pageCount(), pager.diskReads());
    }

    @Override
    public synchronized void close() throws IOException {
        pager.close();
    }

    void check() throws IOException {
        tree.check();
    }

    void failAfter(int writes) {
        pager.failAfter(writes);
    }

    private static byte[] key(String key) {
        byte[] bytes = key.getBytes(StandardCharsets.UTF_8);
        if (bytes.length == 0 || bytes.length > BPlusTree.MAX_KEY) {
            throw new IllegalArgumentException("A key must have 1 to " + BPlusTree.MAX_KEY + " bytes.");
        }
        return bytes;
    }

    private static Optional<String> text(byte[] bytes) {
        return bytes == null ? Optional.empty() : Optional.of(new String(bytes, StandardCharsets.UTF_8));
    }
}
