// 113-HttpServerApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the web server.

import files.FileHandler;
import http.HttpHandler;
import http.HttpResponse;
import http.HttpServer;
import http.HttpStatus;

import java.io.IOException;
import java.net.BindException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

public class HttpServerApp {

    public static void main(String[] args) throws IOException {

        Path folder = Path.of(args.length > 0 ? args[0] : "www");
        int port = 8080;

        if (args.length > 1) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                port = -1;
            }
        }
        if (!Files.isDirectory(folder) || port < 0 || port > 65535) {
            System.out.println("Usage: java -cp out HttpServerApp [folder] [port]");
            System.out.println("The folder must exist: " + folder.toAbsolutePath());
            return;
        }

        HttpHandler files = new FileHandler(folder);

        // One path is answered by the program, everything else is a file.
        HttpHandler handler = request -> request.path().equals("/api/time")
                ? HttpResponse.text(HttpStatus.OK, "application/json", "{\"time\": \"" + Instant.now() + "\"}\n")
                : files.handle(request);

        try (HttpServer server = new HttpServer(port, handler, System.out::println)) {

            server.start();
            System.out.println("===== HTTP SERVER FROM SCRATCH =====");
            System.out.println("Open http://localhost:" + server.port() + " in your browser.");
            System.out.println("Press Enter to stop the server.");
            System.in.read();
            System.out.println("Goodbye!");
        } catch (BindException e) {
            System.out.println("The port " + port + " is already used. Choose another one as second argument.");
        }
    }
}
