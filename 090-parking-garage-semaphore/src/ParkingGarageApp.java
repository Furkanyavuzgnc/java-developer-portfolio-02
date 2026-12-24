// 090-ParkingGarageApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu for watching a simulation and comparing
// garages of different sizes.

import garage.GarageReport;
import garage.GarageSimulation;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Scanner;

public class ParkingGarageApp {

    public static void main(String[] args) throws InterruptedException {

        Scanner scanner = new Scanner(System.in);

        while (true) {

            System.out.println("\n===== PARKING GARAGE =====");
            System.out.println("1. Watch 20 Cars (3 spaces)");
            System.out.println("2. Compare Garage Sizes (300 cars)");
            System.out.println("3. Exit");
            System.out.print("Enter your choice: ");

            if (!scanner.hasNextLine()) {
                break;
            }

            switch (scanner.nextLine().trim()) {
                case "1" -> watch();
                case "2" -> compare();
                case "3" -> {
                    System.out.println("Goodbye!");
                    return;
                }
                default -> System.out.println("Invalid choice! Please select 1-3.");
            }
        }
    }

    private static void watch() throws InterruptedException {

        GarageReport report = new GarageSimulation(3, System.out::println).run(20, 45, 90);

        System.out.println("\nServed cars       : " + report.served());
        System.out.println("Drivers who left  : " + report.gaveUp());
        System.out.println("Highest occupancy : " + report.highestOccupancy() + " of 3");
        System.out.println("Income            : " + BigDecimal.valueOf(report.incomeCents(), 2));
    }

    private static void compare() throws InterruptedException {

        System.out.printf("%n%6s %7s %8s %9s %10s %10s%n", "Spaces", "Served", "Gave up", "Max used", "Avg wait", "Income");

        for (int spaces : new int[]{5, 10, 20, 30, 40}) {

            GarageReport report = new GarageSimulation(spaces, _ -> { }).run(300, 7, 90);

            System.out.printf(Locale.ROOT, "%6d %7d %8d %9d %7.1f ms %10s%n", spaces, report.served(),
                    report.gaveUp(), report.highestOccupancy(), report.averageWaitMillis(),
                    BigDecimal.valueOf(report.incomeCents(), 2));
        }
    }
}
