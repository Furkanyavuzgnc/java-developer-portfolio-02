// 147-Client.java
// Author: Furkan Yavuz Genç
// Description: One connection with everything that belongs to it.

package server;

import resp.CommandReader;
import resp.Reply;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class Client {

    // A client that does not read its answers must not fill the memory.
    private static final int MAX_WAITING = 64 * 1024 * 1024;

    private final SocketChannel channel;
    private final SelectionKey key;
    private final StringBuilder replies = new StringBuilder();
    private final Deque<ByteBuffer> output = new ArrayDeque<>();
    private long waiting;
    private boolean closing;

    final CommandReader reader = new CommandReader();
    final Set<String> channels = new LinkedHashSet<>();

    // Commands after MULTI, or null
    List<List<String>> transaction;
    boolean transactionFailed;

    Client(SocketChannel channel, SelectionKey key) {
        this.channel = channel;
        this.key = key;
    }

    // Returns false if the client has closed the connection.
    boolean read(ByteBuffer buffer) throws IOException {
        int count = channel.read(buffer.clear());
        if (count > 0) {
            reader.add(buffer.flip());
        }
        return count >= 0;
    }

    void reply(Reply reply) {
        Reply.append(replies, reply);
    }

    // Closes the connection after everything has been sent.
    void closeLater() {
        closing = true;
    }

    boolean isClosing() {
        return closing;
    }

    // Sends as much as the network accepts now. The rest follows when the
    // selector reports that there is space again.
    void write() throws IOException {

        if (!replies.isEmpty()) {
            output.add(ByteBuffer.wrap(replies.toString().getBytes(StandardCharsets.ISO_8859_1)));
            waiting += replies.length();
            replies.setLength(0);
        }

        while (!output.isEmpty()) {
            waiting -= channel.write(output.getFirst());
            if (output.getFirst().hasRemaining()) {
                break;
            }
            output.removeFirst();
        }

        if (waiting > MAX_WAITING) {
            throw new IOException("The client is too slow.");
        }
        if (output.isEmpty() && closing) {
            close();
        } else {
            // While many replies wait, no new commands are read.
            key.interestOps(output.isEmpty() ? SelectionKey.OP_READ
                    : waiting > MAX_WAITING / 4 ? SelectionKey.OP_WRITE : SelectionKey.OP_READ | SelectionKey.OP_WRITE);
        }
    }

    boolean isOpen() {
        return channel.isOpen();
    }

    void close() {
        key.cancel();
        try {
            channel.close();
        } catch (IOException e) {
            // It is already broken.
        }
    }
}
