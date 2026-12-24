// 137-Connection.java
// Author: Furkan Yavuz Genç
// Description: One client. All methods are called by the single thread of
// the server.

package websocket;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.SocketChannel;
import java.util.ArrayDeque;
import java.util.Deque;

public final class Connection {

    // A client that reads too slowly must not fill the memory of the server.
    private static final int MAX_WAITING_BYTES = 8_000_000;

    private final SocketChannel channel;
    private final SelectionKey key;
    private final Deque<ByteBuffer> waiting = new ArrayDeque<>();
    private long waitingBytes;
    private boolean closeAfterWriting;

    final FrameDecoder decoder;

    // The request until it is complete, then null
    ByteArrayOutputStream head = new ByteArrayOutputStream();
    long lastSeen = System.nanoTime();

    Connection(SocketChannel channel, SelectionKey key, int maxMessage) {
        this.channel = channel;
        this.key = key;
        this.decoder = new FrameDecoder(maxMessage);
    }

    boolean isWebSocket() {
        return head == null && !closeAfterWriting;
    }

    public void send(String text) {
        send(Frames.text(text));
    }

    // Never waits. What the network cannot take now is written later.
    void send(ByteBuffer data) {

        if (closeAfterWriting || !channel.isOpen()) {
            return;
        }

        waiting.add(data);
        waitingBytes += data.remaining();

        if (waitingBytes > MAX_WAITING_BYTES) {
            closeNow();
            return;
        }

        write();
    }

    void write() {

        try {
            while (!waiting.isEmpty()) {

                ByteBuffer data = waiting.peek();
                waitingBytes -= channel.write(data);

                if (data.hasRemaining()) {
                    // The selector tells us when there is space again.
                    key.interestOpsOr(SelectionKey.OP_WRITE);
                    return;
                }

                waiting.remove();
            }

            key.interestOpsAnd(~SelectionKey.OP_WRITE);

            if (closeAfterWriting) {
                // Only tell the client that nothing follows. It closes the
                // connection, or the server does it after a timeout.
                channel.shutdownOutput();
            }
        } catch (IOException e) {
            closeNow();
        }
    }

    void sendAndClose(ByteBuffer data) {
        if (closeAfterWriting) {
            return;
        }
        waiting.add(data);
        waitingBytes += data.remaining();
        closeAfterWriting = true;
        write();
    }

    void closeNow() {
        key.cancel();
        try {
            channel.close();
        } catch (IOException e) {
            // Nothing else can be done.
        }
    }

    boolean isOpen() {
        return channel.isOpen();
    }

    boolean isClosing() {
        return closeAfterWriting;
    }

    SocketChannel channel() {
        return channel;
    }
}
