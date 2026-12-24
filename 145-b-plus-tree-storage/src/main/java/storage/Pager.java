// 145-Pager.java
// Author: Furkan Yavuz Genç
// Description: Reads and writes pages of 4096 bytes and guarantees that a
// commit is complete or does not happen at all.

package storage;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.CRC32;

/*
 * Page 0 contains the information about the file. The last 4 bytes of every
 * page are a checksum.
 *
 * A commit changes several pages, and the computer could be switched off in the
 * middle. So the new pages are written to a second file (the journal) first:
 *
 *   1. write all changed pages and a checksum to the journal
 *   2. write them to the data file
 *   3. empty the journal
 *
 * If the program finds a complete journal when it starts, it repeats step 2. An
 * incomplete journal means that step 2 has not started, so it is ignored.
 */
final class Pager implements AutoCloseable {

    static final int PAGE_SIZE = 4096;
    static final int USABLE = PAGE_SIZE - 4;

    private static final int MAGIC = 0x42545245;
    private static final int JOURNAL_MAGIC = 0x4A4F5552;
    private static final int CACHE_PAGES = 1_000;

    private final FileChannel file;
    private final FileChannel journal;

    // Changed since the last commit
    private final Map<Integer, byte[]> changed = new TreeMap<>();

    // The page that was not used for the longest time is removed first.
    private final Map<Integer, byte[]> cache = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, byte[]> eldest) {
            return size() > CACHE_PAGES;
        }
    };

    private int pageCount;
    // The first free page. Each free page contains the number of the next one.
    private int firstFree;
    private int root;
    private long entries;

    private long diskReads;
    private boolean broken;

    // Only for tests: how many writes are possible before the "power failure"?
    private int writesUntilFailure = -1;

    Pager(Path path) throws IOException {

        file = FileChannel.open(path, StandardOpenOption.CREATE, StandardOpenOption.READ, StandardOpenOption.WRITE);
        FileChannel openedJournal = null;

        try {
            lock(path);
            openedJournal = FileChannel.open(path.resolveSibling(path.getFileName() + ".journal"),
                    StandardOpenOption.CREATE, StandardOpenOption.READ, StandardOpenOption.WRITE);
            journal = openedJournal;
            recover();

            if (file.size() == 0) {
                pageCount = 1;
            } else {
                readHeader();
            }
        } catch (IOException | RuntimeException e) {
            file.close();
            if (openedJournal != null) {
                openedJournal.close();
            }
            throw e;
        }
    }

    private void lock(Path path) throws IOException {
        FileLock lock;
        try {
            lock = file.tryLock();
        } catch (OverlappingFileLockException e) {
            lock = null;
        }
        if (lock == null) {
            throw new IOException(path + " is already open.");
        }
    }

    // ----- Pages -----

    byte[] read(int id) throws IOException {

        byte[] page = changed.get(id);

        if (page == null) {
            page = cache.get(id);
        }
        if (page == null) {
            if (id < 1 || id >= pageCount) {
                throw new IOException("The page " + id + " does not exist.");
            }
            page = readFromDisk(id);
            cache.put(id, page);
        }

        return page;
    }

    private byte[] readFromDisk(int id) throws IOException {

        ByteBuffer buffer = ByteBuffer.allocate(PAGE_SIZE);

        while (buffer.hasRemaining()) {
            if (file.read(buffer, (long) id * PAGE_SIZE + buffer.position()) < 0) {
                throw new IOException("The file is too short.");
            }
        }

        diskReads++;

        if (buffer.getInt(USABLE) != checksum(buffer.array(), USABLE)) {
            throw new IOException("The page " + id + " is damaged.");
        }

        return buffer.array();
    }

    // Only in memory until the next commit
    void write(int id, byte[] page) {
        cache.remove(id);
        changed.put(id, page);
    }

    int allocate() throws IOException {
        if (firstFree == 0) {
            return pageCount++;
        }
        int id = firstFree;
        firstFree = ByteBuffer.wrap(read(id)).getInt();
        return id;
    }

    void free(int id) {
        write(id, ByteBuffer.allocate(PAGE_SIZE).putInt(firstFree).array());
        firstFree = id;
    }

    // ----- Commit -----

    void commit() throws IOException {

        if (broken) {
            throw new IOException("An earlier commit has failed. Please open the file again.");
        }
        if (changed.isEmpty()) {
            return;
        }

        changed.put(0, header());
        changed.values().forEach(page -> ByteBuffer.wrap(page).putInt(USABLE, checksum(page, USABLE)));

        // If something goes wrong now, nobody knows what is on the disk.
        broken = true;
        writeJournal();
        for (Map.Entry<Integer, byte[]> entry : changed.entrySet()) {
            write(file, ByteBuffer.wrap(entry.getValue()), (long) entry.getKey() * PAGE_SIZE);
        }
        force(file);
        clearJournal();
        broken = false;

        changed.remove(0);
        cache.putAll(changed);
        changed.clear();
    }

    void rollback() throws IOException {
        if (!changed.isEmpty()) {
            changed.clear();
            if (file.size() == 0) {
                pageCount = 1;
                firstFree = 0;
                root = 0;
                entries = 0;
            } else {
                readHeader();
            }
        }
    }

    private void writeJournal() throws IOException {

        ByteBuffer buffer = ByteBuffer.allocate(8 + PAGE_SIZE + 4);
        CRC32 crc = new CRC32();
        long position = 0;

        buffer.putInt(JOURNAL_MAGIC).putInt(changed.size()).flip();
        position += append(buffer, position, crc);

        for (Map.Entry<Integer, byte[]> entry : changed.entrySet()) {
            buffer.clear().putInt(entry.getKey()).put(entry.getValue()).flip();
            position += append(buffer, position, crc);
        }

        buffer.clear().putInt((int) crc.getValue()).flip();
        write(journal, buffer, position);

        // Without this, the operating system could write the data file first.
        force(journal);
    }

    private int append(ByteBuffer buffer, long position, CRC32 crc) throws IOException {
        int length = buffer.remaining();
        crc.update(buffer.array(), 0, length);
        write(journal, buffer, position);
        return length;
    }

    private void clearJournal() throws IOException {
        countWrite();
        journal.truncate(0);
        journal.force(true);
    }

    private void recover() throws IOException {

        long size = journal.size();

        if (size == 0) {
            return;
        }

        if (isJournalComplete(size)) {
            ByteBuffer entry = ByteBuffer.allocate(4 + PAGE_SIZE);
            for (long position = 8; position < size - 4; position += entry.capacity()) {
                readFully(journal, entry.clear(), position);
                int id = entry.flip().getInt();
                write(file, entry, (long) id * PAGE_SIZE);
            }
            force(file);
        }

        clearJournal();
    }

    private boolean isJournalComplete(long size) throws IOException {

        if (size < 12) {
            return false;
        }

        ByteBuffer start = ByteBuffer.allocate(8);
        readFully(journal, start, 0);
        start.flip();

        if (start.getInt() != JOURNAL_MAGIC || size != 12 + start.getInt() * (4L + PAGE_SIZE)) {
            return false;
        }

        CRC32 crc = new CRC32();
        ByteBuffer part = ByteBuffer.allocate(8192);

        for (long position = 0; position < size - 4; position += part.limit()) {
            part.clear().limit((int) Math.min(part.capacity(), size - 4 - position));
            readFully(journal, part, position);
            crc.update(part.flip());
        }

        ByteBuffer expected = ByteBuffer.allocate(4);
        readFully(journal, expected, size - 4);
        return expected.getInt(0) == (int) crc.getValue();
    }

    // ----- Header -----

    private byte[] header() {
        return ByteBuffer.allocate(PAGE_SIZE).putInt(MAGIC).putInt(pageCount).putInt(firstFree).putInt(root)
                .putLong(entries).array();
    }

    private void readHeader() throws IOException {
        ByteBuffer header = ByteBuffer.wrap(readFromDisk(0));
        if (header.getInt() != MAGIC) {
            throw new IOException("This is not a storage file.");
        }
        pageCount = header.getInt();
        firstFree = header.getInt();
        root = header.getInt();
        entries = header.getLong();
    }

    // ----- Helpers -----

    private static int checksum(byte[] bytes, int length) {
        CRC32 crc = new CRC32();
        crc.update(bytes, 0, length);
        return (int) crc.getValue();
    }

    private static void readFully(FileChannel channel, ByteBuffer buffer, long position) throws IOException {
        long next = position;
        while (buffer.hasRemaining()) {
            int count = channel.read(buffer, next);
            if (count < 0) {
                throw new IOException("The file is too short.");
            }
            next += count;
        }
    }

    private void write(FileChannel channel, ByteBuffer buffer, long position) throws IOException {
        if (writesUntilFailure == 0) {
            // Also test pages that were only written half.
            buffer.limit(buffer.position() + buffer.remaining() / 2);
        }
        long next = position;
        while (buffer.hasRemaining()) {
            next += channel.write(buffer, next);
        }
        countWrite();
    }

    private void force(FileChannel channel) throws IOException {
        countWrite();
        channel.force(true);
    }

    private void countWrite() throws IOException {
        if (writesUntilFailure == 0) {
            throw new IOException("Simulated power failure");
        }
        if (writesUntilFailure > 0) {
            writesUntilFailure--;
        }
    }

    void failAfter(int writes) {
        writesUntilFailure = writes;
    }

    int root() {
        return root;
    }

    void setRoot(int id) {
        root = id;
    }

    long entries() {
        return entries;
    }

    void setEntries(long count) {
        entries = count;
    }

    int pageCount() {
        return pageCount;
    }

    int firstFree() {
        return firstFree;
    }

    long diskReads() {
        return diskReads;
    }

    // Changes without a commit are lost.
    @Override
    public void close() throws IOException {
        try (file; journal) {
            changed.clear();
        }
    }
}
