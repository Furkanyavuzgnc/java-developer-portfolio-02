// 075-DiningPhilosophersApp.java
// Author: Furkan Yavuz Genç
// Description: A console menu for running the dinner with the wrong strategy
// and with three correct ones.

import dining.DinnerResult;
import dining.DinnerTable;
import dining.EatingStrategy;
import dining.NaiveStrategy;
import dining.OrderedForksStrategy;
import dining.TimeoutStrategy;
import dining.WaiterStrategy;

import java.util.List;
import java.util.Scanner;

public class DiningPhilosophersApp {

    private static final int PHILOSOPHERS = 5;

    public static void main(String[] args) throws InterruptedException {

        Scanner scanner = new Scanner(System.in);

        while (true) {

            System.out.println("\n===== DINING PHILOSOPHERS =====");
            System.out.println("1. Naive Strategy (causes a deadlock)");
            System.out.println("2. Ordered Forks");
            System.out.println("3. Waiter");
            System.out.println("4. Timeout");
            System.out.println("5. Compare All Strategies");
            System.out.println("6. Exit");
            System.out.print("Enter your choice: ");

            if (!scanner.hasNextLine()) {
                break;
            }

            switch (scanner.nextLine().trim()) {
                case "1" -> watchDinner(new NaiveStrategy());
                case "2" -> watchDinner(new OrderedForksStrategy());
                case "3" -> watchDinner(new WaiterStrategy(PHILOSOPHERS));
                case "4" -> {
                    TimeoutStrategy strategy = new TimeoutStrategy();
                    watchDinner(strategy);
                    System.out.println("Forks were put down " + strategy.retries() + " times to avoid a deadlock.");
                }
                case "5" -> compare();
                case "6" -> {
                    System.out.println("Goodbye!");
                    return;
                }
                default -> System.out.println("Invalid choice! Please select 1-6.");
            }
        }
    }

    private static void watchDinner(EatingStrategy strategy) throws InterruptedException {

        System.out.println("\n" + strategy.name() + ":");
        printResult(new DinnerTable(PHILOSOPHERS, 3, true).serve(strategy));
    }

    private static void printResult(DinnerResult result) {

        if (!result.deadlocked()) {
            System.out.println("Everybody has finished after " + result.milliseconds() + " ms.");
            return;
        }

        System.out.println("DEADLOCK! Nobody can eat anymore:");

        for (int fork = 0; fork < result.forkOwners().size(); fork++) {
            System.out.println("  Fork " + fork + " is held by " + result.forkOwners().get(fork));
        }

        System.out.println("The dinner was cancelled by interrupting all threads.");
    }

    private static void compare() throws InterruptedException {

        List<EatingStrategy> strategies = List.of(new NaiveStrategy(), new OrderedForksStrategy(),
                new WaiterStrategy(PHILOSOPHERS), new TimeoutStrategy());

        System.out.printf("%n%-26s %6s %8s  %s%n", "Strategy", "Meals", "Time", "Result");

        for (EatingStrategy strategy : strategies) {
            DinnerResult result = new DinnerTable(PHILOSOPHERS, 20, false).serve(strategy);
            System.out.printf("%-26s %6d %5d ms  %s%n", result.strategy(), result.totalMeals(),
                    result.milliseconds(), result.deadlocked() ? "DEADLOCK" : "finished");
        }
    }
}
