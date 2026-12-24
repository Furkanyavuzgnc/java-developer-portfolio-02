// 083-QueueSimulationApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu for changing the settings and comparing the
// results.

import market.Experiment;
import market.QueuePolicy;
import market.Report;
import market.Settings;

import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class QueueSimulationApp {

    private static final Scanner scanner = new Scanner(System.in);

    // 80 customers per hour, 3 minutes each: 4 checkouts are just not enough.
    private static Settings settings = new Settings(5, 80, 3, 10, QueuePolicy.SHORTEST_QUEUE);

    public static void main(String[] args) {

        try {
            boolean running = true;

            while (running) {

                showMenu();

                try {
                    switch (readLine("Enter your choice: ")) {
                        case "1" -> changeSettings();
                        case "2" -> compareCheckouts();
                        case "3" -> comparePolicies();
                        case "4" -> {
                            double limit = readNumber("Longest acceptable average wait (minutes): ");
                            System.out.println("You need " + Experiment.checkoutsNeeded(settings, limit) + " checkouts.");
                        }
                        case "5" -> running = false;
                        default -> System.out.println("Invalid choice! Please select 1-5.");
                    }
                } catch (NumberFormatException e) {
                    System.out.println("Error: Please enter a number.");
                } catch (IllegalArgumentException e) {
                    System.out.println("Error: " + e.getMessage());
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }

        System.out.println("Goodbye!");
    }

    private static void showMenu() {

        System.out.println("\n===== SUPERMARKET SIMULATION =====");
        System.out.println("Checkouts: " + settings.checkouts() + ", customers per hour: " + settings.customersPerHour()
                + ", minutes per customer: " + settings.averageServiceMinutes());
        System.out.println("Policy: " + settings.policy().description());
        System.out.println("1. Change Settings");
        System.out.println("2. Compare the Number of Checkouts");
        System.out.println("3. Compare the Queue Policies");
        System.out.println("4. How Many Checkouts Are Needed?");
        System.out.println("5. Exit");
    }

    private static void changeSettings() {

        int checkouts = (int) readNumber("Checkouts: ");
        double customers = readNumber("Customers per hour: ");
        double minutes = readNumber("Average minutes per customer: ");

        for (QueuePolicy policy : QueuePolicy.values()) {
            System.out.println("  " + (policy.ordinal() + 1) + " = " + policy.description());
        }

        int policy = (int) readNumber("Policy: ");

        if (policy < 1 || policy > QueuePolicy.values().length) {
            throw new IllegalArgumentException("This policy does not exist.");
        }

        settings = new Settings(checkouts, customers, minutes, settings.openingHours(),
                QueuePolicy.values()[policy - 1]);
    }

    private static void compareCheckouts() {

        int from = Math.max(1, settings.checkouts() - 2);
        int to = Math.min(50, settings.checkouts() + 3);
        printHeader("Checkouts");

        for (int checkouts = from; checkouts <= to; checkouts++) {
            Settings variant = settings.withCheckouts(checkouts);
            printRow(String.valueOf(checkouts), variant, Experiment.average(variant));
        }

        System.out.println("A load of 100% or more means that the queue keeps growing.");
    }

    private static void comparePolicies() {

        printHeader("Policy");

        for (QueuePolicy policy : QueuePolicy.values()) {
            Settings variant = settings.withPolicy(policy);
            printRow(policy.name(), variant, Experiment.average(variant));
        }
    }

    private static void printHeader(String name) {
        System.out.printf("%n%-15s %6s %10s %10s %10s %8s %6s%n",
                name, "Load", "Avg wait", "95% below", "Longest", "Queue", "Busy");
    }

    private static void printRow(String name, Settings variant, Report report) {
        System.out.printf(Locale.ROOT, "%-15s %5.0f%% %6.1f min %6.1f min %6.1f min %8d %5.0f%%%n",
                name, variant.load() * 100, report.averageWait(), report.wait95(), report.longestWait(),
                report.longestQueue(), report.utilization() * 100);
    }

    private static double readNumber(String prompt) {
        return Double.parseDouble(readLine(prompt).replace(',', '.'));
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
