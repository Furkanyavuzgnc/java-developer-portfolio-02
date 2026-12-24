// 108-SchedulingSimulatorApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu, the Gantt chart and the tables.

import scheduling.ProcessFile;
import scheduling.ProcessSpec;
import scheduling.ProcessState;
import scheduling.Scheduler;
import scheduling.Schedulers;
import scheduling.Simulation;
import scheduling.Simulation.Result;
import scheduling.Slice;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.Scanner;

public class SchedulingSimulatorApp {

    private static final int CHART_WIDTH = 78;

    private static final Scanner scanner = new Scanner(System.in);

    private static List<ProcessSpec> processes;
    private static int quantum = 3;

    public static void main(String[] args) {

        System.out.println("===== CPU SCHEDULING SIMULATOR =====");
        load("data/processes.txt");

        if (processes == null) {
            createRandom();
        }

        try {
            while (true) {

                System.out.println("\n1. Show the Processes");
                System.out.println("2. Run One Scheduler");
                System.out.println("3. Compare All Schedulers");
                System.out.println("4. Create Random Processes");
                System.out.println("5. Load a File");
                System.out.println("6. Change the Quantum (now " + quantum + ")");
                System.out.println("7. Exit");

                switch (readLine("Enter your choice: ")) {
                    case "1" -> showProcesses();
                    case "2" -> runOne();
                    case "3" -> compare();
                    case "4" -> {
                        createRandom();
                        showProcesses();
                    }
                    case "5" -> load(readLine("File: "));
                    case "6" -> quantum = readNumber("Quantum (1-100): ", 1, 100);
                    case "7" -> {
                        System.out.println("Goodbye!");
                        return;
                    }
                    default -> System.out.println("Invalid choice! Please select 1-7.");
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }
    }

    private static void load(String file) {
        try {
            processes = ProcessFile.read(Path.of(file));
            System.out.println(processes.size() + " processes were loaded from " + file + ".");
        } catch (NoSuchFileException | InvalidPathException e) {
            System.out.println("Error: The file does not exist: " + file);
        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void createRandom() {

        Random random = new Random();
        List<ProcessSpec> created = new ArrayList<>();
        int arrival = 0;

        for (int i = 1; i <= 6; i++) {
            created.add(new ProcessSpec("P" + i, arrival, 1 + random.nextInt(10), 1 + random.nextInt(5)));
            arrival += random.nextInt(6);
        }

        processes = created;
    }

    private static void showProcesses() {
        System.out.printf("%n%-8s %8s %8s %8s%n", "Name", "Arrival", "Burst", "Priority");
        for (ProcessSpec process : processes) {
            System.out.printf("%-8s %8d %8d %8d%n", process.name(), process.arrival(), process.burst(),
                    process.priority());
        }
    }

    private static void runOne() {

        List<Scheduler> schedulers = Schedulers.all(quantum);

        for (int i = 0; i < schedulers.size(); i++) {
            System.out.println("  " + (i + 1) + ") " + schedulers.get(i).name());
        }

        int number = readNumber("Scheduler: ", 1, schedulers.size());
        Result result = Simulation.run(processes, schedulers.get(number - 1));

        System.out.println("\n" + result.scheduler());
        printChart(result);

        System.out.printf("%n%-8s %8s %8s %8s %11s%n", "Name", "Finish", "Waiting", "Response", "Turnaround");
        for (ProcessState process : result.processes()) {
            System.out.printf("%-8s %8d %8d %8d %11d%n", process.spec().name(), process.finish(),
                    process.waiting(), process.response(), process.turnaround());
        }

        System.out.printf(Locale.ROOT, "%nCPU utilization: %.1f%%, context switches: %d%n",
                result.utilization(), result.contextSwitches());
    }

    // One row for each process. A long simulation is scaled down.
    private static void printChart(Result result) {

        int total = result.totalTime();
        int scale = Math.max(1, Math.ceilDiv(total, CHART_WIDTH));

        for (ProcessState process : result.processes()) {

            char[] row = " ".repeat(Math.ceilDiv(total, scale)).toCharArray();

            // Dots show that the process exists but does not run.
            for (int i = process.spec().arrival() / scale; i < Math.ceilDiv(process.finish(), scale); i++) {
                row[i] = '.';
            }
            for (Slice slice : result.slices()) {
                if (process.spec().name().equals(slice.name())) {
                    for (int i = slice.start() / scale; i < Math.ceilDiv(slice.end(), scale); i++) {
                        row[i] = '#';
                    }
                }
            }

            System.out.printf("%-8s |%s|%n", process.spec().name(), new String(row));
        }

        System.out.printf("%8s  0%" + Math.max(1, Math.ceilDiv(total, scale) - 1) + "s ms%n", "", total);

        if (scale > 1) {
            System.out.println("One character stands for " + scale + " ms.");
        }
    }

    private static void compare() {

        System.out.printf("%n%-26s %9s %9s %11s %9s%n", "Average (ms)", "Waiting", "Response", "Turnaround", "Switches");

        for (Scheduler scheduler : Schedulers.all(quantum)) {
            Result result = Simulation.run(processes, scheduler);
            System.out.printf(Locale.ROOT, "%-26s %9.2f %9.2f %11.2f %9d%n", result.scheduler(),
                    result.average(ProcessState::waiting), result.average(ProcessState::response),
                    result.average(ProcessState::turnaround), result.contextSwitches());
        }
    }

    private static int readNumber(String prompt, int min, int max) {

        while (true) {

            String input = readLine(prompt);

            try {
                int number = Integer.parseInt(input);
                if (number >= min && number <= max) {
                    return number;
                }
            } catch (NumberFormatException e) {
                // The message below also helps here.
            }

            System.out.println("Please enter a number from " + min + " to " + max + ".");
        }
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
