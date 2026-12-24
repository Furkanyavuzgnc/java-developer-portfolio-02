// 137-WhiteboardApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the server.

package whiteboard;

import websocket.WebSocketServer;

import java.io.IOException;
import java.io.InputStream;
import java.net.BindException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class WhiteboardApp {

    public static void main(String[] args) throws IOException {

        int port = 8080;

        try {
            port = args.length > 0 ? Integer.parseInt(args[0]) : port;
        } catch (NumberFormatException e) {
            System.out.println("Error: The port must be a number.");
            return;
        }

        try (WebSocketServer server = new WebSocketServer(port, readPage(), Duration.ofSeconds(20),
                new Whiteboard(20_000))) {
            System.out.println("===== WEBSOCKET WHITEBOARD =====");
            System.out.println("Open http://localhost:" + server.port() + " in two browser windows.");
            System.out.println("Stop the server with Ctrl+C.");
            server.run();
        } catch (BindException e) {
            System.out.println("Error: Port " + port + " is already in use. Start the program with another number.");
        } catch (IllegalArgumentException e) {
            System.out.println("Error: The port must be between 0 and 65535.");
        }
    }

    static String readPage() throws IOException {
        try (InputStream input = WhiteboardApp.class.getResourceAsStream("/whiteboard.html")) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
