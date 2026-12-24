// 147-AppendLog.java
// Author: Furkan Yavuz Genç
// Description: Saves all changes at the end of a file, so nothing is lost
// when the server stops.

package store;

import resp.CommandReader;
import resp.ProtocolException;
import resp.Reply;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/*
 * The file contains the commands in the same format as the network. Writing at
 * the end is fast. The disadvantage: a counter that was increased a million
 * times needs a million lines. So the file is written again if it has become
 * much too long.
 */
public final class AppendLog implements AutoCloseable {

    private static final int BUFFER_SIZE = 64 * 1024;
    private static final List<String> MULTI = List.of("MULTI");
    private static final List<String> EXEC = List.of("EXEC");
    private static final String EMPTY_TRANSACTION = "*1\r\n$5\r\nMULTI\r\n";

    private final Path file;
    private FileChannel channel;
    private final StringBuilder buffer = new StringBuilder();
    private boolean unsafe;

    public AppendLog(Path file) throws IOException {
        this.file = file;
        this.channel = open(file);
    }

    private static FileChannel open(Path file) throws IOException {
        return FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.READ, StandardOpenOption.WRITE);
    }

    /*
     * Executes all stored commands and returns their number.
     *
     * If the computer was switched off while writing, the last command is
     * incomplete. It is cut off, and so is a transaction without its EXEC:
     * a transaction happens completely or not at all.
     */
    public int load(Consumer<List<String>> executor) throws IOException {

        CommandReader reader = new CommandReader();
        ByteBuffer part = ByteBuffer.allocate(BUFFER_SIZE);
        List<List<String>> transaction = null;
        long complete = 0;
        int count = 0;

        channel.position(0);

        while (channel.read(part.clear()) >= 0) {
            reader.add(part.flip());
            List<String> command;
            while ((command = next(reader)) != null) {
                count++;
                if (command.equals(MULTI)) {
                    transaction = new ArrayList<>();
                } else if (command.equals(EXEC) && transaction != null) {
                    transaction.forEach(executor);
                    transaction = null;
                } else if (transaction != null) {
                    transaction.add(command);
                } else {
                    executor.accept(command);
                }
                if (transaction == null) {
                    complete = reader.consumed();
                }
            }
        }

        channel.truncate(complete);
        channel.position(complete);
        return count;
    }

    // An incomplete end is normal, but wrong data in the middle is not. Then a
    // person must decide what to do.
    private List<String> next(CommandReader reader) throws IOException {
        try {
            return reader.next();
        } catch (ProtocolException e) {
            throw new IOException(file + " is damaged at byte " + reader.consumed() + ": " + e.getMessage());
        }
    }

    public void add(List<String> command) {
        int start = buffer.length() - EMPTY_TRANSACTION.length();
        if (command.equals(EXEC) && start >= 0 && buffer.indexOf(EMPTY_TRANSACTION, start) == start) {
            // The transaction has changed nothing.
            buffer.setLength(start);
            return;
        }
        Reply.append(buffer, Reply.of(command));
        if (buffer.length() > BUFFER_SIZE) {
            flush();
        }
    }

    // Gives the data to the operating system. This is enough if only the
    // program crashes.
    public void flush() {
        if (buffer.isEmpty()) {
            return;
        }
        ByteBuffer bytes = ByteBuffer.wrap(buffer.toString().getBytes(StandardCharsets.ISO_8859_1));
        buffer.setLength(0);
        try {
            while (bytes.hasRemaining()) {
                channel.write(bytes);
            }
        } catch (IOException e) {
            // Without a working log, the server must not say "OK" any more.
            throw new UncheckedIOException(e);
        }
        unsafe = true;
    }

    // Waits until the data is really on the disk. This is slow, so it is only
    // done once per second.
    public void sync() {
        flush();
        if (unsafe) {
            try {
                channel.force(false);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            unsafe = false;
        }
    }

    // Writes a new file and replaces the old one in a single step. A crash in
    // between does no harm.
    public void rewrite(Database database) throws IOException {

        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Files.deleteIfExists(temporary);

        try (AppendLog target = new AppendLog(temporary)) {
            database.snapshot(target::add);
        }

        sync();
        channel.close();
        try {
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            channel = open(file);
            channel.position(channel.size());
        }
    }

    @Override
    public void close() throws IOException {
        try {
            sync();
        } finally {
            channel.close();
        }
    }
}
