// 117-ServiceDiscoveryApp.java
// Author: Furkan Yavuz Genç
// Description: A console program. Start it several times to see how the
// programs find each other.

import discovery.Discovery;
import discovery.DiscoveryListener;
import discovery.ServiceInfo;

import java.io.IOException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class ServiceDiscoveryApp {

    private static final String HELP = """
            announce <name> <type> <port>   Offer a service, for example: announce photos web 8080
            withdraw <name>                 Stop offering a service
            list                            Show all services on this computer
            help                            Show this text
            exit                            Say goodbye and quit
            crash                           Quit without saying goodbye""";

    public static void main(String[] args) {

        System.out.println("===== UDP SERVICE DISCOVERY =====");
        System.out.println("Start this program several times to see how the programs find each other.");
        System.out.println(HELP);

        DiscoveryListener listener = new DiscoveryListener() {
            @Override
            public void appeared(ServiceInfo service) {
                System.out.println("[+] " + describe(service));
            }

            @Override
            public void disappeared(ServiceInfo service, String reason) {
                System.out.println("[-] " + describe(service) + ": " + reason);
            }
        };

        try (Discovery discovery = new Discovery(listener)) {
            runCommands(discovery);
        } catch (IOException e) {
            System.out.println("The network cannot be used: " + e.getMessage());
        }

        System.out.println("Goodbye!");
    }

    private static void runCommands(Discovery discovery) {

        Scanner scanner = new Scanner(System.in);

        try {
            while (true) {

                System.out.print("> ");
                String[] parts = scanner.nextLine().trim().split("\\s+");

                switch (parts[0]) {
                    case "announce" -> announce(discovery, parts);
                    case "withdraw" -> {
                        if (parts.length != 2 || !discovery.withdraw(parts[1])) {
                            System.out.println("This program does not offer such a service.");
                        }
                    }
                    case "list" -> list(discovery.services());
                    case "help" -> System.out.println(HELP);
                    case "exit" -> {
                        return;
                    }
                    // Simulates a program that ends without any cleanup.
                    case "crash" -> Runtime.getRuntime().halt(1);
                    case "" -> {
                        // Nothing was entered.
                    }
                    default -> System.out.println("Unknown command. Enter help to see all commands.");
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }
    }

    private static void announce(Discovery discovery, String[] parts) {

        if (parts.length != 4) {
            System.out.println("Usage: announce <name> <type> <port>");
            return;
        }

        try {
            discovery.announce(ServiceInfo.create(parts[1], parts[2], Integer.parseInt(parts[3])));
        } catch (NumberFormatException e) {
            System.out.println("The port must be a number.");
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    private static void list(List<ServiceInfo> services) {

        if (services.isEmpty()) {
            System.out.println("No services were found.");
        }

        for (ServiceInfo service : services) {
            System.out.println("  " + describe(service));
        }
    }

    private static String describe(ServiceInfo service) {
        return "%s (%s) on port %d".formatted(service.name(), service.type(), service.port());
    }
}
