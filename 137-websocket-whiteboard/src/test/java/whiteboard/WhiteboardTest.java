// 137-WhiteboardTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the complete server with the WebSocket client of the
// JDK.

package whiteboard;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import websocket.WebSocketServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(30)
class WhiteboardTest {

    private static final String LINE = "line #ff0000 4 0.1 0.2 0.3 1";

    private final HttpClient http = HttpClient.newHttpClient();
    private WebSocketServer server;
    private Thread thread;
    private int port;

    @BeforeEach
    void start() throws IOException {
        server = new WebSocketServer(0, WhiteboardApp.readPage(), Duration.ofMillis(300), new Whiteboard(1000));
        port = server.port();
        thread = Thread.ofPlatform().start(() -> {
            try {
                server.run();
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    @AfterEach
    void stop() throws InterruptedException {
        server.close();
        thread.join();
        // close() would wait until all WebSockets have said goodbye.
        http.shutdownNow();
    }

    private final class User implements WebSocket.Listener {

        private final BlockingQueue<String> received = new LinkedBlockingQueue<>();
        private final CompletableFuture<Integer> closed = new CompletableFuture<>();
        private final StringBuilder part = new StringBuilder();
        private final WebSocket socket;

        private User() {
            socket = http.newWebSocketBuilder().buildAsync(URI.create("ws://localhost:" + port + "/socket"), this).join();
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            part.append(data);
            if (last) {
                received.add(part.toString());
                part.setLength(0);
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int code, String reason) {
            closed.complete(code);
            return null;
        }

        private String next() throws InterruptedException {
            return received.poll(5, TimeUnit.SECONDS);
        }

        private void send(String text) {
            socket.sendText(text, true).join();
        }
    }

    @Test
    void linesReachAllOthersAndLaterUsers() throws Exception {

        User ann = new User();
        assertEquals("users 1", ann.next());
        User bob = new User();
        assertEquals("users 2", bob.next());
        assertEquals("users 2", ann.next());

        ann.send(LINE);
        assertEquals(LINE, bob.next());

        User cem = new User();
        assertEquals(LINE, cem.next());
        assertEquals("users 3", cem.next());

        bob.next();
        bob.socket.sendClose(WebSocket.NORMAL_CLOSURE, "").join();
        assertEquals(1000, bob.closed.get());

        // The sender does not get its own line back.
        assertEquals("users 3", ann.next());
        assertEquals("users 2", ann.next());

        ann.send("clear");
        assertEquals("users 2", cem.next());
        assertEquals("clear", cem.next());
        assertEquals("users 3", new User().next());
    }

    @Test
    void unknownMessagesCloseTheConnection() throws Exception {
        for (String text : List.of("hello", "line red 4 0 0 1 1", "line #ff0000 99 0 0 1 1", LINE + "\n", "users 9",
                "line #ff0000 4 0 0 1.5 1", "x".repeat(5000))) {
            User user = new User();
            user.send(text);
            assertEquals(text.length() > 4096 ? 1009 : 1008, user.closed.get(5, TimeUnit.SECONDS), text);
        }
    }

    @Test
    void manyUsersAndManyLines() throws Exception {

        List<User> users = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            users.add(new User());
        }
        for (int i = 0; i < 100; i++) {
            for (User user : users) {
                user.send("line #0000ff 1 0 0 1 0." + i);
            }
        }
        for (User user : users) {
            int lines = 0;
            while (lines < 29 * 100) {
                String text = user.next();
                assertTrue(text != null, "Some lines are missing: " + lines);
                lines += text.startsWith("line") ? 1 : 0;
            }
        }
    }

    // The client of the JDK answers pings automatically.
    @Test
    void pingsKeepGoodConnectionsAndEndSilentOnes() throws Exception {

        User ann = new User();

        try (Socket silent = new Socket(InetAddress.getLoopbackAddress(), port)) {
            silent.getOutputStream().write(upgrade("http://localhost:" + port).getBytes(StandardCharsets.US_ASCII));
            // Never answers a ping, so the server closes the connection.
            silent.getInputStream().readAllBytes();
        } catch (IOException e) {
            // "Connection reset" is also fine.
        }

        assertEquals("users 1", ann.next());
        assertEquals("users 2", ann.next());
        assertEquals("users 1", ann.next());
        ann.send(LINE);
        assertEquals(LINE, new User().next());
    }

    private String upgrade(String origin) {
        return "GET /socket HTTP/1.1\r\nHost: localhost:" + port + "\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
                + "Sec-WebSocket-Version: 13\r\nSec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==\r\nOrigin: " + origin
                + "\r\n\r\n";
    }

    private String raw(String request) throws IOException {
        try (Socket socket = new Socket(InetAddress.getLoopbackAddress(), port)) {
            socket.getOutputStream().write(request.getBytes(StandardCharsets.US_ASCII));
            return new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8).lines().findFirst()
                    .orElse("");
        }
    }

    @Test
    void refusesForeignPagesAndWrongRequests() throws IOException {
        assertEquals("HTTP/1.1 403 Forbidden", raw(upgrade("https://example.com")));
        assertEquals("HTTP/1.1 400 Bad Request", raw("GET /socket HTTP/1.1\r\n\r\n"));
        assertEquals("HTTP/1.1 400 Bad Request", raw("nonsense\r\n\r\n"));
        assertEquals("HTTP/1.1 405 Method Not Allowed", raw("POST / HTTP/1.1\r\n\r\n"));
        assertEquals("HTTP/1.1 431 Request Header Fields Too Large", raw("GET / HTTP/1.1\r\nA: " + "a".repeat(8200)));
    }

    @Test
    void deliversThePage() throws Exception {
        HttpResponse<String> page = http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, page.statusCode());
        assertTrue(page.body().contains("<canvas"));
    }
}
