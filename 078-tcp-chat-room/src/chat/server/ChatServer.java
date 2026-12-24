// 078-ChatServer.java
// Author: Furkan Yavuz Genç
// Description: Accepts connections and starts one virtual thread for each
// client. It also manages names and sends messages to everybody.

package chat.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ChatServer implements AutoCloseable {

    private static final int MAX_CLIENTS = 100;

    private final ServerSocket serverSocket;

    // The key is the name in lower case, so "Ada" and "ada" are the same person.
    private final Map<String, ClientHandler> clients = new ConcurrentHashMap<>();

    // Port 0 lets the system choose a free port, which is useful for tests.
    public ChatServer(int port) throws IOException {
        serverSocket = new ServerSocket(port);
    }

    public int port() {
        return serverSocket.getLocalPort();
    }

    // Accept clients until the server is closed.
    public void run() {

        while (!serverSocket.isClosed()) {
            try {
                Socket socket = serverSocket.accept();

                // Virtual threads are cheap, so blocking calls are no problem.
                Thread.startVirtualThread(new ClientHandler(this, socket));
            } catch (IOException e) {
                if (!serverSocket.isClosed()) {
                    log("A connection failed: " + e.getMessage());
                }
            }
        }
    }

    // putIfAbsent is atomic: two clients can never get the same name.
    boolean register(String name, ClientHandler client) {
        return clients.size() < MAX_CLIENTS && clients.putIfAbsent(key(name), client) == null;
    }

    // Remove the client only if the name still belongs to it.
    boolean unregister(String name, ClientHandler client) {
        return clients.remove(key(name), client);
    }

    void broadcast(String message) {
        log(message);
        clients.values().forEach(client -> client.send(message));
    }

    ClientHandler find(String name) {
        return clients.get(key(name));
    }

    List<String> names() {
        return clients.values().stream().map(ClientHandler::name).sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    void log(String message) {
        System.out.println("[server] " + message);
    }

    @Override
    public void close() throws IOException {
        serverSocket.close();
        clients.values().forEach(ClientHandler::disconnect);
    }
}
