// 147-RedisServerApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the server.

import server.RedisServer;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Scanner;

public class RedisServerApp {

    public static void main(String[] args) {

        // One more than the real Redis, so that both can run.
        int port = args.length > 0 && args[0].matches("\\d{1,5}") ? Integer.parseInt(args[0]) : 6380;
        Path file = Path.of("appendonly.aof");

        try (RedisServer server = new RedisServer(port, file)) {

            server.start();
            System.out.println("===== REDIS PROTOCOL SERVER =====");
            System.out.println("Loaded " + server.loadedCommands() + " commands from " + file + ".");
            System.out.println("Listening on localhost:" + server.port() + ". Type \"exit\" to stop.");

            Scanner scanner = new Scanner(System.in);
            while (scanner.hasNextLine() && !scanner.nextLine().strip().equalsIgnoreCase("exit")) {
                System.out.println("Type \"exit\" to stop. Commands belong into RedisClientApp.");
            }
        } catch (IOException | IllegalArgumentException | IllegalStateException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
