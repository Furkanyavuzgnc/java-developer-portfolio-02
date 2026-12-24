// 091-RoutePlannerApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu for planning routes between the example
// cities.

import routes.Goal;
import routes.Road;
import routes.RoadMap;
import routes.Route;
import routes.RoutePlanner;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Scanner;

public class RoutePlannerApp {

    private static final Scanner scanner = new Scanner(System.in);
    private static final RoadMap map = RoadMap.example();
    private static final RoutePlanner planner = new RoutePlanner(map);

    public static void main(String[] args) {

        try {
            boolean running = true;

            while (running) {

                System.out.println("\n===== ROUTE PLANNER =====");
                System.out.println("1. Plan a Route");
                System.out.println("2. Show Three Alternatives");
                System.out.println("3. Show the Map");
                System.out.println("4. Add a Road");
                System.out.println("5. Exit");

                try {
                    switch (readLine("Enter your choice: ")) {
                        case "1" -> planRoute();
                        case "2" -> showAlternatives();
                        case "3" -> showMap();
                        case "4" -> addRoad();
                        case "5" -> running = false;
                        default -> System.out.println("Invalid choice! Please select 1-5.");
                    }
                } catch (NumberFormatException e) {
                    System.out.println("Error: Please enter a valid number.");
                } catch (IllegalArgumentException e) {
                    System.out.println("Error: " + e.getMessage());
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }

        System.out.println("Goodbye!");
    }

    // Show the best route for each goal, so they can be compared.
    private static void planRoute() {

        String from = map.cityNamed(readLine("From: "));
        String to = map.cityNamed(readLine("To: "));

        for (Goal goal : Goal.values()) {
            Optional<Route> route = planner.find(from, to, goal);

            if (route.isEmpty()) {
                System.out.println("There is no connection between " + from + " and " + to + ".");
                return;
            }

            System.out.println("\n" + goal.name() + ":");
            show(route.get());
        }
    }

    private static void showAlternatives() {

        String from = map.cityNamed(readLine("From: "));
        String to = map.cityNamed(readLine("To: "));
        System.out.println("1 = shortest, 2 = fastest, 3 = cheapest");
        int number = Integer.parseInt(readLine("Goal: "));

        if (number < 1 || number > Goal.values().length) {
            throw new IllegalArgumentException("This goal does not exist.");
        }

        Goal goal = Goal.values()[number - 1];
        List<Route> routes = planner.findAlternatives(from, to, goal, 3);

        if (routes.isEmpty()) {
            System.out.println("There is no connection between " + from + " and " + to + ".");
        }

        for (int i = 0; i < routes.size(); i++) {
            System.out.println("\n" + (i == 0 ? "Best: " + goal.description() : "Alternative " + i) + ":");
            show(routes.get(i));
        }
    }

    private static void show(Route route) {

        if (route.roads().isEmpty()) {
            System.out.println("  You are already there.");
            return;
        }

        System.out.println("  " + String.join(" -> ", route.cities()));
        System.out.printf("  %d km, %d h %02d min, toll %s%n", route.kilometers(), route.minutes() / 60,
                route.minutes() % 60, BigDecimal.valueOf(route.tollCents(), 2));
    }

    private static void showMap() {

        for (String city : map.cities()) {
            System.out.println(city);
            for (Road road : map.roadsFrom(city)) {
                System.out.printf("   -> %-12s %4d km %4d min  toll %s%n", road.to(), road.kilometers(),
                        road.minutes(), BigDecimal.valueOf(road.tollCents(), 2));
            }
        }
    }

    private static void addRoad() {

        String from = existingOrNew(readLine("From: "));
        String to = existingOrNew(readLine("To: "));

        if (from.isEmpty() || to.isEmpty() || from.equalsIgnoreCase(to)) {
            throw new IllegalArgumentException("Two different cities are required.");
        }

        int kilometers = Integer.parseInt(readLine("Kilometers: "));
        int minutes = Integer.parseInt(readLine("Minutes: "));
        int toll = new BigDecimal(readLine("Toll: ").replace(',', '.')).movePointRight(2).intValue();

        map.addRoad(new Road(from, to, kilometers, minutes, toll));
        System.out.println("The road was added.");
    }

    // Use the known spelling, otherwise "riverton" would become a new city.
    private static String existingOrNew(String name) {
        return map.cities().stream().filter(city -> city.equalsIgnoreCase(name)).findFirst().orElse(name);
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
