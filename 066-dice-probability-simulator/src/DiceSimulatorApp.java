// 066-DiceSimulatorApp.java
// Author: Furkan Yavuz Genç
// Description: A console application that compares simulated dice results
// with the exact probabilities.

import dice.DiceExpression;
import dice.Distribution;
import dice.ProbabilityCalculator;

import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.Scanner;
import java.util.TreeSet;

public class DiceSimulatorApp {

    private static final int ROLLS = 1_000_000;
    private static final int BAR_WIDTH = 40;
    private static final int MAX_BARS = 60;

    private static final Scanner scanner = new Scanner(System.in);
    private static final Random random = new Random();

    public static void main(String[] args) {

        try {
            boolean running = true;

            while (running) {

                System.out.println("\n===== DICE PROBABILITY SIMULATOR =====");
                System.out.println("1. Roll Dice");
                System.out.println("2. Compare Simulation and Theory");
                System.out.println("3. Chance of Reaching a Target");
                System.out.println("4. See How Accuracy Improves");
                System.out.println("5. Exit");

                running = runChoice(readLine("Enter your choice: "));
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }

        System.out.println("Goodbye!");
    }

    private static boolean runChoice(String choice) {

        try {
            switch (choice) {
                case "1" -> {
                    DiceExpression dice = readDice();
                    System.out.println("You rolled " + dice.roll(random)
                            + " (possible: " + dice.min() + " to " + dice.max() + ")");
                }
                case "2" -> compare(readDice());
                case "3" -> showTarget(readDice());
                case "4" -> showConvergence(readDice());
                case "5" -> {
                    return false;
                }
                default -> System.out.println("Invalid choice! Please select 1-5.");
            }
        } catch (NumberFormatException e) {
            System.out.println("Error: Please enter a whole number.");
        } catch (IllegalArgumentException | UnsupportedOperationException e) {
            System.out.println("Error: " + e.getMessage());
        }

        return true;
    }

    private static DiceExpression readDice() {
        return DiceExpression.parse(readLine("Dice (for example 2d6, d20+5, 4d6k3): "));
    }

    // Show a histogram: the bar is the simulation, the last column the theory.
    private static void compare(DiceExpression dice) {

        Distribution simulated = ProbabilityCalculator.simulate(dice, ROLLS, random);
        Distribution exact = ProbabilityCalculator.exact(dice);

        double highest = exact.probabilities().values().stream()
                .mapToDouble(Double::doubleValue).max().orElse(1);

        if (exact.probabilities().size() <= MAX_BARS) {

            System.out.println("\nTotal  Simulated     Exact");

            for (int total : new TreeSet<>(exact.probabilities().keySet())) {

                int bar = (int) Math.round(simulated.probability(total) / highest * BAR_WIDTH);
                System.out.printf(Locale.ROOT, "%5d %9.3f%% %8.3f%%  %s%n", total,
                        100 * simulated.probability(total), 100 * exact.probability(total),
                        "#".repeat(bar));
            }
        } else {
            System.out.println("There are too many totals for a chart, so only the summary is shown.");
        }

        System.out.printf(Locale.ROOT, "%nMean:               simulated %.3f, exact %.3f%n",
                simulated.mean(), exact.mean());
        System.out.printf(Locale.ROOT, "Standard deviation: simulated %.3f, exact %.3f%n",
                simulated.standardDeviation(), exact.standardDeviation());
    }

    private static void showTarget(DiceExpression dice) {

        int target = Integer.parseInt(readLine("Target total: "));
        double chance = ProbabilityCalculator.exact(dice).atLeast(target);

        System.out.printf(Locale.ROOT, "The chance of rolling %d or more with %s is %.2f%%.%n",
                target, dice, 100 * chance);
    }

    // The error becomes about ten times smaller with a hundred times more rolls.
    private static void showConvergence(DiceExpression dice) {

        double exact = ProbabilityCalculator.exact(dice).mean();
        System.out.printf(Locale.ROOT, "%nExact mean: %.4f%n", exact);
        System.out.printf("%10s %12s %10s%n", "Rolls", "Mean", "Error");

        for (int rolls = 10; rolls <= ROLLS; rolls *= 10) {
            double mean = ProbabilityCalculator.simulate(dice, rolls, random).mean();
            System.out.printf(Locale.ROOT, "%10d %12.4f %10.4f%n", rolls, mean, Math.abs(mean - exact));
        }
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
