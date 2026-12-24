// 137-WebSocketServer.java
// Author: Furkan Yavuz Genç
// Description: Serves one web page and any number of WebSocket connections
// with a single thread.

package websocket;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.StandardSocketOptions;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/*
 * With one thread per connection, 1000 idle clients would need 1000 waiting
 * threads. A selector watches all connections at once and reports only those
 * where something happens. Because there is only one thread, the application
 * needs no locks. On the other hand, nothing here may ever wait.
 */
public final class WebSocketServer implements AutoCloseable {

    private static final int MAX_HEAD = 8_192;
    private static final int MAX_MESSAGE = 4_096;

    private final ServerSocketChannel server;
    private final Selector selector;
    private final byte[] page;
    private final WebSocketHandler handler;
    private final Duration pingInterval;
    private final ByteBuffer input = ByteBuffer.allocate(16_384);
    private final Set<Connection> connections = new LinkedHashSet<>();
    private volatile boolean running = true;

    // Port 0 chooses any free port.
    public WebSocketServer(int port, String page, Duration pingInterval, WebSocketHandler handler) throws IOException {
        this.page = page.getBytes(StandardCharsets.UTF_8);
        this.handler = handler;
        this.pingInterval = pingInterval;
        this.selector = Selector.open();
        this.server = ServerSocketChannel.open();
        server.bind(new InetSocketAddress(InetAddress.getLoopbackAddress(), port));
        server.configureBlocking(false);
        server.register(selector, SelectionKey.OP_ACCEPT);
    }

    public int port() throws IOException {
        return ((InetSocketAddress) server.getLocalAddress()).getPort();
    }

    // Runs until close() is called.
    public void run() throws IOException {

        long nextCheck = System.nanoTime() + pingInterval.toNanos();

        while (running) {

            long millis = (nextCheck - System.nanoTime()) / 1_000_000;

            if (millis <= 0) {
                checkConnections();
                nextCheck = System.nanoTime() + pingInterval.toNanos();
            } else {
                selector.select(millis);
            }

            Iterator<SelectionKey> keys = selector.selectedKeys().iterator();

            while (keys.hasNext()) {
                SelectionKey key = keys.next();
                // The selector never removes keys from this set itself.
                keys.remove();
                handle(key);
            }

            removeClosed();
        }

        connections.forEach(Connection::closeNow);
        server.close();
        selector.close();
    }

    private void handle(SelectionKey key) {

        if (!key.isValid()) {
            return;
        }
        if (key.isAcceptable()) {
            accept();
            return;
        }

        Connection connection = (Connection) key.attachment();

        if (key.isWritable()) {
            connection.write();
        }
        if (key.isValid() && key.isReadable()) {
            read(connection);
        }
    }

    private void accept() {
        try {
            SocketChannel channel = server.accept();
            if (channel == null) {
                return;
            }
            channel.configureBlocking(false);
            // Send small messages immediately, so that drawing feels direct.
            channel.setOption(StandardSocketOptions.TCP_NODELAY, true);
            SelectionKey key = channel.register(selector, SelectionKey.OP_READ);
            Connection connection = new Connection(channel, key, MAX_MESSAGE);
            key.attach(connection);
            connections.add(connection);
        } catch (IOException e) {
            // The client has already gone.
        }
    }

    private void read(Connection connection) {

        input.clear();

        try {
            if (connection.channel().read(input) < 0) {
                connection.closeNow();
                return;
            }
        } catch (IOException e) {
            connection.closeNow();
            return;
        }

        input.flip();

        // After the end, the data of the client is ignored.
        if (connection.isClosing()) {
            return;
        }

        connection.lastSeen = System.nanoTime();

        if (connection.head != null) {
            readHead(connection);
        }
        if (connection.isWebSocket() && input.hasRemaining()) {
            readMessages(connection);
        }
    }

    // Reads until the empty line. The bytes after it already belong to the
    // first messages.
    private void readHead(Connection connection) {

        while (input.hasRemaining()) {

            byte last = input.get();
            connection.head.write(last);

            if (connection.head.size() > MAX_HEAD) {
                answer(connection, "431 Request Header Fields Too Large", "text/plain", "Too large".getBytes(StandardCharsets.US_ASCII));
                return;
            }

            // Only look at the text after a line break.
            if (last == '\n') {
                String head = connection.head.toString(StandardCharsets.ISO_8859_1);
                if (head.endsWith("\r\n\r\n")) {
                    answerRequest(connection, HttpRequest.parse(head));
                    return;
                }
            }
        }
    }

    private void answerRequest(Connection connection, HttpRequest request) {

        if (request == null) {
            answer(connection, "400 Bad Request", "text/plain", "Bad request".getBytes(StandardCharsets.US_ASCII));
        } else if (request.path().equals("/socket")) {
            upgrade(connection, request);
        } else if (!request.method().equals("GET")) {
            answer(connection, "405 Method Not Allowed", "text/plain", "Only GET".getBytes(StandardCharsets.US_ASCII));
        } else if (request.path().equals("/")) {
            answer(connection, "200 OK", "text/html; charset=utf-8", page);
        } else {
            answer(connection, "404 Not Found", "text/plain", "Not found".getBytes(StandardCharsets.US_ASCII));
        }
    }

    private void upgrade(Connection connection, HttpRequest request) {

        if (!request.isWebSocket()) {
            answer(connection, "400 Bad Request", "text/plain", "WebSocket expected".getBytes(StandardCharsets.US_ASCII));
            return;
        }
        if (!request.isSameOrigin()) {
            answer(connection, "403 Forbidden", "text/plain", "Foreign page".getBytes(StandardCharsets.US_ASCII));
            return;
        }

        connection.head = null;
        connection.send(ByteBuffer.wrap(("HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\n"
                + "Connection: Upgrade\r\nSec-WebSocket-Accept: " + request.acceptKey() + "\r\n\r\n")
                .getBytes(StandardCharsets.ISO_8859_1)));
        handler.opened(connection);
    }

    private static void answer(Connection connection, String status, String type, byte[] body) {
        byte[] head = ("HTTP/1.1 " + status + "\r\nContent-Type: " + type + "\r\nContent-Length: " + body.length
                + "\r\nX-Content-Type-Options: nosniff\r\nConnection: close\r\n\r\n")
                .getBytes(StandardCharsets.ISO_8859_1);
        connection.sendAndClose(ByteBuffer.allocate(head.length + body.length).put(head).put(body).flip());
    }

    private void readMessages(Connection connection) {

        try {
            for (Message message : connection.decoder.decode(input)) {
                switch (message) {
                    case Message.Text(var text) -> handler.received(connection, text);
                    case Message.Ping(var data) -> connection.send(Frames.pong(data));
                    case Message.Pong _ -> {
                        // lastSeen was already updated.
                    }
                    case Message.Close(var code) -> {
                        connection.sendAndClose(Frames.close(code == 1005 ? 1000 : code));
                        return;
                    }
                }
            }
        } catch (ProtocolException e) {
            connection.sendAndClose(Frames.close(e.code()));
        }
    }

    // A computer that was switched off does not say goodbye. Therefore every
    // client must answer a ping from time to time.
    private void checkConnections() {

        long now = System.nanoTime();

        for (Connection connection : connections) {
            if (now - connection.lastSeen > 2 * pingInterval.toNanos()) {
                connection.closeNow();
            } else if (connection.isWebSocket()) {
                connection.send(Frames.ping());
            }
        }
    }

    private void removeClosed() {

        List<Connection> closed = new ArrayList<>();
        connections.removeIf(connection -> {
            boolean remove = !connection.isOpen();
            if (remove && connection.head == null) {
                closed.add(connection);
            }
            return remove;
        });
        closed.forEach(handler::closed);
    }

    // Can be called by another thread.
    @Override
    public void close() {
        running = false;
        selector.wakeup();
    }
}
