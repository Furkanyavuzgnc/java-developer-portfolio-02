// 078-ChatRoomApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the chat server or a client. Run it once as a server
// and then several times as a client.

import chat.client.ChatClient;
import chat.server.ChatServer;

import java.io.IOException;
import java.util.Scanner;

public class ChatRoomApp {

    private static final int DEFAULT_PORT = 5078;

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        System.out.println("===== TCP CHAT ROOM =====");
        System.out.println("1. Start Server");
        System.out.println("2. Join a Chat");
        System.out.print("Enter your choice: ");

        String choice = scanner.hasNextLine() ? scanner.nextLine().trim() : "";

        try {
            switch (choice) {
                case "1" -> startServer();
                case "2" -> {
                    System.out.print("Server address (Enter = localhost): ");
                    String host = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
                    new ChatClient().run(host.isEmpty() ? "localhost" : host, DEFAULT_PORT, scanner);
                }
                default -> System.out.println("Invalid choice!");
            }
        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void startServer() throws IOException {

        try (ChatServer server = new ChatServer(DEFAULT_PORT)) {
            System.out.println("The server is running on port " + server.port() + ". Stop it with Ctrl+C.");
            server.run();
        }
    }
}
