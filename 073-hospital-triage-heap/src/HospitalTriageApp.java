// 073-HospitalTriageApp.java
// Author: Furkan Yavuz Genç
// Description: A console emergency room that uses the binary heap to decide
// which patient is next.

import triage.Patient;
import triage.Severity;
import triage.TriageDesk;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.stream.Collectors;

public class HospitalTriageApp {

    private static final Scanner scanner = new Scanner(System.in);
    private static final TriageDesk desk = new TriageDesk();

    public static void main(String[] args) {

        System.out.println("This is a data structure exercise, not a medical tool.");

        // Example patients with invented names.
        desk.register("Deniz", Severity.STANDARD);
        desk.register("Ege", Severity.URGENT);
        desk.register("Mira", Severity.NON_URGENT);

        try {
            boolean running = true;

            while (running) {
                showMenu();
                running = runChoice(readLine("Enter your choice: "));
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }

        System.out.println("Treated patients: " + desk.treated() + ", too late: " + desk.treatedLate());
    }

    private static void showMenu() {

        System.out.println("\n===== HOSPITAL TRIAGE (minute " + desk.minute() + ") =====");
        System.out.println("1. Register a Patient");
        System.out.println("2. Treat the Next Patient");
        System.out.println("3. Show the Queue");
        System.out.println("4. Change a Triage Level");
        System.out.println("5. Patient Leaves");
        System.out.println("6. Let Time Pass");
        System.out.println("7. Show the Heap as a Tree");
        System.out.println("8. Exit");
    }

    private static boolean runChoice(String choice) {

        try {
            switch (choice) {
                case "1" -> register();
                case "2" -> treatNext();
                case "3" -> showQueue();
                case "4" -> {
                    Patient patient = desk.reassess(readNumber("Ticket: "), readSeverity());
                    System.out.println(patient.name() + " is now " + patient.severity() + ".");
                }
                case "5" -> System.out.println(desk.leave(readNumber("Ticket: ")).name() + " left the hospital.");
                case "6" -> {
                    int minutes = readNumber("Minutes (1-600): ");

                    if (minutes < 1 || minutes > 600) {
                        throw new IllegalArgumentException("Please enter 1 to 600 minutes.");
                    }

                    desk.passTime(minutes);
                }
                case "7" -> showTree();
                case "8" -> {
                    return false;
                }
                default -> System.out.println("Invalid choice! Please select 1-8.");
            }
        } catch (NumberFormatException e) {
            System.out.println("Error: Please enter a whole number.");
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }

        return true;
    }

    private static void register() {

        String name = readLine("Name: ");

        if (name.isEmpty()) {
            throw new IllegalArgumentException("The name cannot be empty.");
        }

        Patient patient = desk.register(name, readSeverity());
        System.out.println("Ticket " + patient.ticket() + " was created.");
    }

    private static Severity readSeverity() {

        for (Severity severity : Severity.values()) {
            System.out.println("  " + severity.level() + " = " + severity
                    + " (within " + severity.maxWaitMinutes() + " min)");
        }

        return Severity.ofLevel(readNumber("Triage level: "));
    }

    private static void treatNext() {

        if (!desk.hasPatients()) {
            System.out.println("Nobody is waiting.");
            return;
        }

        Patient patient = desk.treatNext();
        System.out.println("Next: " + patient.name() + " (ticket " + patient.ticket() + ", "
                + patient.severity() + ", waited " + desk.waitingMinutes(patient) + " min)");
    }

    private static void showQueue() {

        List<Patient> queue = desk.queue();

        if (queue.isEmpty()) {
            System.out.println("Nobody is waiting.");
            return;
        }

        System.out.printf("%6s  %-15s %-12s %7s%n", "Ticket", "Name", "Level", "Waiting");

        for (Patient patient : queue) {
            System.out.printf("%6d  %-15s %-12s %4d min%s%n", patient.ticket(), patient.name(),
                    patient.severity(), desk.waitingMinutes(patient), desk.isLate(patient) ? "  LATE!" : "");
        }
    }

    // Each line is one level of the tree. The top is the next patient.
    private static void showTree() {

        for (List<Patient> level : desk.heapLevels()) {
            System.out.println("  " + level.stream()
                    .map(patient -> patient.name() + "(" + patient.severity().level() + ")")
                    .collect(Collectors.joining("   ")));
        }
    }

    private static int readNumber(String prompt) {
        return Integer.parseInt(readLine(prompt));
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
