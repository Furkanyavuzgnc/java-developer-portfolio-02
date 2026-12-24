// 095-PortScannerApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu of the scanner. It can also open a test port
// to see how the scanner works.

import scanner.PortResult;
import scanner.PortScanner;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class PortScannerApp {

    private static final Scanner scanner = new Scanner(System.in);
    private static ServerSocket testServer;

    public static void main(String[] args) throws InterruptedException {

        System.out.println("This program checks only the computer on which it is running.");

        try {
            boolean running = true;

            while (running) {

                System.out.println("\n===== LOCALHOST PORT SCANNER =====");
                System.out.println("1. Scan Common Ports (1-1024)");
                System.out.println("2. Scan All Ports");
                System.out.println("3. Scan a Range");
                System.out.println("4. Open a Test Port");
                System.out.println("5. Exit");

                try {
                    switch (readLine("Enter your choice: ")) {
                        case "1" -> scan(1, 1024);
                        case "2" -> scan(1, PortScanner.MAX_PORT);
                        case "3" -> scan(Integer.parseInt(readLine("First port: ")),
                                Integer.parseInt(readLine("Last port: ")));
                        case "4" -> openTestPort();
                        case "5" -> running = false;
                        default -> System.out.println("Invalid choice! Please select 1-5.");
                    }
                } catch (NumberFormatException e) {
                    System.out.println("Error: Please enter a whole number.");
                } catch (IllegalArgumentException e) {
                    System.out.println("Error: " + e.getMessage());
                } catch (IOException e) {
                    System.out.println("Error: The test port could not be opened.");
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }

        System.out.println("Goodbye!");
    }

    private static void scan(int first, int last) throws InterruptedException {

        System.out.println("Scanning...");
        long start = System.nanoTime();
        List<PortResult> open = new PortScanner(2000, 300).scan(first, last);
        double seconds = (System.nanoTime() - start) / 1e9;

        if (!open.isEmpty()) {
            System.out.printf("%n%6s  %-22s %s%n", "Port", "Usual service", "Greeting");
        }

        for (PortResult result : open) {
            System.out.printf("%6d  %-22s %s%n", result.port(), result.service(), result.banner());
        }

        System.out.printf(Locale.ROOT, "%d of %d ports are open. The scan took %.1f seconds.%n",
                open.size(), last - first + 1, seconds);
    }

    // A very small server that greets every visitor.
    private static void openTestPort() throws IOException {

        if (testServer != null) {
            System.out.println("The test port " + testServer.getLocalPort() + " is already open.");
            return;
        }

        // Port 0 means: choose any free port.
        testServer = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());

        Thread.startVirtualThread(() -> {
            while (true) {
                try (Socket socket = testServer.accept()) {
                    socket.getOutputStream().write("Hello from the test server!\r\n".getBytes());
                } catch (IOException e) {
                    // One lost visitor is not important.
                }
            }
        });

        System.out.println("The test port " + testServer.getLocalPort() + " is open until the program ends.");
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
