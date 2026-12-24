// 146-ReverseProxyApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the proxy with the settings of a file.

import proxy.ProxyConfig;
import proxy.ReverseProxy;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Scanner;

public class ReverseProxyApp {

    public static void main(String[] args) {

        Path file = Path.of(args.length > 0 ? args[0] : "proxy.properties");

        try (ReverseProxy proxy = new ReverseProxy(ProxyConfig.load(file),
                text -> System.out.println(LocalTime.now().truncatedTo(ChronoUnit.SECONDS) + " " + text))) {

            proxy.start();
            System.out.println("===== REVERSE PROXY =====");
            System.out.println("Listening on http://localhost:" + proxy.port());
            System.out.println("Press Enter for the status, or type \"exit\".");

            Scanner scanner = new Scanner(System.in);
            while (scanner.hasNextLine() && !scanner.nextLine().strip().equalsIgnoreCase("exit")) {
                System.out.println(proxy.statusText());
            }
        } catch (IOException | IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
