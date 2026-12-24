// 078-ChatClient.java
// Author: Furkan Yavuz Genç
// Description: The console client. One thread prints messages of the server
// while the main thread reads the keyboard.

package chat.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class ChatClient {

    private static final int CONNECT_TIMEOUT_MS = 5000;

    public void run(String host, int port, Scanner keyboard) throws IOException {

        try (Socket socket = new Socket()) {

            socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            System.out.println("Connected to " + host + ":" + port);

            PrintWriter output = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
            Thread reader = Thread.ofVirtual().start(() -> printMessages(socket));

            while (keyboard.hasNextLine()) {

                String line = keyboard.nextLine();
                output.println(line);

                // checkError notices when the server has closed the connection.
                if (line.strip().equals("/quit") || output.checkError()) {
                    break;
                }
            }

            // Tell the server that nothing more will come, then wait for its answer.
            socket.shutdownOutput();
            reader.join(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void printMessages(Socket socket) {

        try {
            BufferedReader input = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            String line;

            while ((line = input.readLine()) != null) {
                System.out.println(line);
            }
        } catch (IOException e) {
            // This happens when the socket is closed on our side.
        }

        System.out.println("The connection was closed.");
    }
}
