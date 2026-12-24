// 099-ElevatorSimulatorApp.java
// Author: Furkan Yavuz Genç
// Description: The console program: watch the elevators live or compare the
// strategies.

import elevator.Building;
import elevator.Direction;
import elevator.Dispatcher;
import elevator.Elevator;
import elevator.Passenger;
import elevator.Traffic;

import java.util.Locale;
import java.util.Random;
import java.util.Scanner;

public class ElevatorSimulatorApp {

    private static final int MAX_SECONDS = 100_000;

    public static void main(String[] args) throws InterruptedException {

        Scanner scanner = new Scanner(System.in);

        while (true) {

            System.out.println("\n===== ELEVATOR SIMULATOR =====");
            System.out.println("1. Watch 40 Seconds (2 elevators, 8 floors)");
            System.out.println("2. Compare the Strategies");
            System.out.println("3. Compare the Number of Elevators");
            System.out.println("4. Exit");
            System.out.print("Enter your choice: ");

            if (!scanner.hasNextLine()) {
                break;
            }

            switch (scanner.nextLine().trim()) {
                case "1" -> watch();
                case "2" -> compareStrategies();
                case "3" -> compareElevators();
                case "4" -> {
                    System.out.println("Goodbye!");
                    return;
                }
                default -> System.out.println("Invalid choice! Please select 1-4.");
            }
        }
    }

    private static void watch() throws InterruptedException {

        Building building = new Building(8, 2, 6, Dispatcher.SHORTEST_TIME);
        Random random = new Random();

        for (int second = 0; second < 40; second++) {

            Traffic.NORMAL.addPassengers(building, random, 4);
            building.step();

            if (second % 4 == 0) {
                draw(building);
                Thread.sleep(400);
            }
        }
    }

    // [2] is a moving elevator with two passengers, |2| has an open door.
    private static void draw(Building building) {

        System.out.println("\nSecond " + building.time());

        for (int floor = building.floors() - 1; floor >= 0; floor--) {

            StringBuilder line = new StringBuilder(String.format("%2d ", floor));

            for (Elevator elevator : building.elevators()) {
                if (elevator.floor() != floor) {
                    line.append("  .   ");
                } else {
                    String sign = elevator.direction() == Direction.UP ? "^"
                            : elevator.direction() == Direction.DOWN ? "v" : " ";
                    line.append(elevator.isDoorOpen() ? " |" + elevator.passengerCount() + "|" + sign + " "
                            : " [" + elevator.passengerCount() + "]" + sign + " ");
                }
            }

            line.append("  waiting: ").append("^".repeat(building.waitingAt(floor, Direction.UP)))
                    .append("v".repeat(building.waitingAt(floor, Direction.DOWN)));
            System.out.println(line);
        }
    }

    private static void compareStrategies() {

        System.out.printf("%n%-9s %-14s %9s %9s %10s %8s%n",
                "Traffic", "Strategy", "Avg wait", "Max wait", "Avg total", "Floors");

        for (Traffic traffic : Traffic.values()) {
            for (Dispatcher dispatcher : Dispatcher.values()) {
                Building building = simulate(20, 4, traffic, dispatcher);
                System.out.printf("%-9s %-14s %s%n", traffic, dispatcher, describe(building));
            }
        }
    }

    private static void compareElevators() {

        System.out.printf("%n%-9s %9s %9s %10s %8s%n", "Elevators", "Avg wait", "Max wait", "Avg total", "Floors");

        for (int elevators = 1; elevators <= 6; elevators++) {
            Building building = simulate(20, elevators, Traffic.NORMAL, Dispatcher.SHORTEST_TIME);
            System.out.printf("%-9d %s%n", elevators, describe(building));
        }
    }

    // One simulated hour. The fixed seed creates the same passengers each time.
    private static Building simulate(int floors, int elevators, Traffic traffic, Dispatcher dispatcher) {

        Building building = new Building(floors, elevators, 10, dispatcher);
        Random random = new Random(99);

        for (int second = 0; second < 3600; second++) {
            traffic.addPassengers(building, random, 7);
            building.step();
        }

        while (!building.isFinished() && building.time() < MAX_SECONDS) {
            building.step();
        }

        return building;
    }

    private static String describe(Building building) {

        double wait = building.passengers().stream().mapToInt(Passenger::waitingTime).average().orElse(0);
        int longest = building.passengers().stream().mapToInt(Passenger::waitingTime).max().orElse(0);
        double total = building.passengers().stream().mapToInt(Passenger::travelTime).average().orElse(0);
        int moved = building.elevators().stream().mapToInt(Elevator::movedFloors).sum();

        return String.format(Locale.ROOT, "%7.1f s %7d s %8.1f s %8d", wait, longest, total, moved);
    }
}
