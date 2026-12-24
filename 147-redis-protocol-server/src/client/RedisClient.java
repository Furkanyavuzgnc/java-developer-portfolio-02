// 147-RedisClient.java
// Author: Furkan Yavuz Genç
// Description: A simple client that waits for every answer.

package client;

import resp.Reply;

import java.io.BufferedInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class RedisClient implements AutoCloseable {

    private final Socket socket;
    private final InputStream input;

    public RedisClient(String host, int port) throws IOException {
        socket = new Socket(host, port);
        socket.setTcpNoDelay(true);
        input = new BufferedInputStream(socket.getInputStream());
    }

    // The arguments can contain all characters, they are sent as UTF-8.
    public Reply send(String... command) throws IOException {
        sendOnly(List.of(command));
        return receive();
    }

    // For pipelining: many commands first, then read all answers.
    public void sendOnly(List<String> command) throws IOException {
        StringBuilder text = new StringBuilder();
        Reply.append(text, Reply.of(command.stream().map(RedisClient::toBytes).toList()));
        socket.getOutputStream().write(text.toString().getBytes(StandardCharsets.ISO_8859_1));
    }

    private static String toBytes(String text) {
        return new String(text.getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1);
    }

    private static String toText(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }

    public Reply receive() throws IOException {

        String line = readLine();
        String rest = line.substring(1);

        return switch (line.charAt(0)) {
            case '+' -> new Reply.Simple(rest);
            case '-' -> new Reply.Error(rest);
            case ':' -> new Reply.Int(Long.parseLong(rest));
            case '$' -> {
                int length = Integer.parseInt(rest);
                if (length < 0) {
                    yield Reply.NULL;
                }
                byte[] bytes = input.readNBytes(length);
                if (bytes.length < length || !readLine().isEmpty()) {
                    throw new EOFException("The answer is incomplete.");
                }
                yield new Reply.Bulk(toText(bytes));
            }
            case '*' -> {
                int count = Integer.parseInt(rest);
                List<Reply> items = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    items.add(receive());
                }
                yield new Reply.Array(count < 0 ? null : items);
            }
            default -> throw new IOException("Unknown answer: " + line);
        };
    }

    private String readLine() throws IOException {
        StringBuilder line = new StringBuilder();
        while (true) {
            int c = input.read();
            if (c < 0) {
                throw new EOFException("The server has closed the connection.");
            }
            if (c == '\n') {
                return line.substring(0, line.length() - 1);
            }
            line.append((char) c);
        }
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
