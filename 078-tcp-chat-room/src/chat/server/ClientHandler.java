// 078-ClientHandler.java
// Author: Furkan Yavuz Genç
// Description: Talks to one client: asks for a name, reads its lines and
// runs its commands. A second thread sends messages from a queue.

package chat.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

class ClientHandler implements Runnable {

    private static final int MAX_MESSAGE_LENGTH = 500;
    private static final int MAX_WAITING_MESSAGES = 200;

    // This object tells the writer thread to stop. It is compared with ==.
    private static final String STOP = new String("stop");

    private final ChatServer server;
    private final Socket socket;

    // A slow client only fills its own queue and never blocks the others.
    private final BlockingQueue<String> outgoing = new LinkedBlockingQueue<>(MAX_WAITING_MESSAGES);

    private volatile String name;

    ClientHandler(ChatServer server, Socket socket) {
        this.server = server;
        this.socket = socket;
    }

    String name() {
        return name;
    }

    @Override
    public void run() {

        Thread.startVirtualThread(this::writeMessages);

        try (BufferedReader input = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {

            if (!askForName(input)) {
                return;
            }

            send("Welcome, " + name + "! Type /help to see all commands.");
            server.broadcast("* " + name + " joined the chat");

            String line;

            while ((line = readLine(input)) != null && !line.equals("/quit")) {
                handle(line.strip());
            }
        } catch (IOException e) {
            // The connection was lost. The finally block cleans up.
        } finally {
            leave();
        }
    }

    // BufferedReader.readLine has no limit, so a client could send an endless
    // line and fill the memory. This method stops after a maximum length.
    private static String readLine(BufferedReader input) throws IOException {

        StringBuilder line = new StringBuilder();
        int symbol;

        while ((symbol = input.read()) != -1 && symbol != '\n') {

            if (symbol != '\r' && line.length() < MAX_MESSAGE_LENGTH) {
                line.append((char) symbol);
            }
        }

        return symbol == -1 && line.isEmpty() ? null : line.toString();
    }

    private boolean askForName(BufferedReader input) throws IOException {

        send("Please enter your name:");
        String wanted;

        while ((wanted = readLine(input)) != null) {

            wanted = wanted.strip();

            if (!wanted.matches("[\\p{L}\\p{N}_-]{2,16}")) {
                send("A name needs 2 to 16 letters or digits. Try again:");
                continue;
            }

            // The name must be set before other threads can see this client.
            name = wanted;

            if (server.register(wanted, this)) {
                return true;
            }

            name = null;
            send("This name is not available. Try again:");
        }

        return false;
    }

    private void handle(String line) {

        if (line.isEmpty()) {
            return;
        }

        if (!line.startsWith("/")) {
            server.broadcast(name + ": " + line);
            return;
        }

        String[] parts = line.split("\\s+", 3);

        switch (parts[0]) {
            case "/help" -> {
                send("/users                  show who is online");
                send("/msg <name> <text>      send a private message");
                send("/me <action>            describe what you do");
                send("/quit                   leave the chat");
            }
            case "/users" -> send("Online: " + String.join(", ", server.names()));
            case "/msg" -> sendPrivate(parts);
            case "/me" -> {
                String action = line.substring(3).strip();
                if (!action.isEmpty()) {
                    server.broadcast("* " + name + " " + action);
                }
            }
            default -> send("Unknown command. Type /help.");
        }
    }

    private void sendPrivate(String[] parts) {

        if (parts.length < 3) {
            send("Use: /msg <name> <text>");
            return;
        }

        ClientHandler receiver = server.find(parts[1]);

        if (receiver == null) {
            send("There is nobody with the name " + parts[1] + ".");
        } else {
            receiver.send("(private) " + name + ": " + parts[2]);
            send("(private to " + receiver.name() + ") " + parts[2]);
        }
    }

    // Called by many threads. Only the writer thread uses the socket output.
    void send(String message) {

        if (!outgoing.offer(message)) {
            server.log("Disconnecting a client that does not read its messages.");
            disconnect();
        }
    }

    private void writeMessages() {

        try (PrintWriter output = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8)) {

            String message;

            while ((message = outgoing.take()) != STOP) {
                output.println(message);
            }
        } catch (IOException e) {
            disconnect();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void leave() {

        // The name is null when the client left before choosing one.
        if (name != null && server.unregister(name, this)) {
            server.broadcast("* " + name + " left the chat");
        }

        // The writer closes the socket after sending the last messages.
        if (!outgoing.offer(STOP)) {
            disconnect();
        }
    }

    void disconnect() {
        try {
            socket.close();
        } catch (IOException e) {
            // There is nothing more to do for a broken connection.
        }
    }
}
