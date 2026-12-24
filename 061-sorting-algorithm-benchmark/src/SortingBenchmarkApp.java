// 061-SortingBenchmarkApp.java
// Author: Furkan Yavuz Genç
// Description: A console menu that races eight sorting algorithms or sorts
// numbers of the user.

import benchmark.Benchmark;
import sorting.BubbleSort;
import sorting.HeapSort;
import sorting.InsertionSort;
import sorting.MergeSort;
import sorting.QuickSort;
import sorting.RadixSort;
import sorting.SelectionSort;
import sorting.ShellSort;
import sorting.SortAlgorithm;

import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class SortingBenchmarkApp {

    private static final int MAX_SIZE = 5_000_000;

    private static final List<SortAlgorithm> ALGORITHMS = List.of(
            new BubbleSort(), new SelectionSort(), new InsertionSort(), new ShellSort(),
            new MergeSort(), new QuickSort(), new HeapSort(), new RadixSort());

    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {

        Benchmark benchmark = new Benchmark(ALGORITHMS);
        System.out.println("Warming up...");
        benchmark.warmUp();

        try {
            boolean running = true;

            while (running) {

                System.out.println("\n===== SORTING ALGORITHM BENCHMARK =====");
                System.out.println("1. Standard Race (1,000 and 10,000 values)");
                System.out.println("2. Large Race (1,000,000 values, fast algorithms)");
                System.out.println("3. Race with Your Own Size");
                System.out.println("4. Sort Your Own Numbers");
                System.out.println("5. Exit");

                switch (readLine("Enter your choice: ")) {
                    case "1" -> {
                        benchmark.run(1_000);
                        benchmark.run(10_000);
                    }
                    case "2" -> benchmark.run(1_000_000);
                    case "3" -> raceWithOwnSize(benchmark);
                    case "4" -> sortOwnNumbers();
                    case "5" -> running = false;
                    default -> System.out.println("Invalid choice! Please select 1-5.");
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }

        System.out.println("Goodbye!");
    }

    private static void raceWithOwnSize(Benchmark benchmark) {

        try {
            int size = Integer.parseInt(readLine("Number of values (1-" + MAX_SIZE + "): "));

            if (size >= 1 && size <= MAX_SIZE) {
                benchmark.run(size);
                return;
            }
        } catch (NumberFormatException e) {
            // Fall through to the shared message below.
        }

        System.out.println("Error: Please enter a number between 1 and " + MAX_SIZE + ".");
    }

    // Every algorithm must produce the same result.
    private static void sortOwnNumbers() {

        try {
            int[] input = Arrays.stream(readLine("Numbers with spaces: ").split("\\s+"))
                    .mapToInt(Integer::parseInt)
                    .toArray();

            for (SortAlgorithm algorithm : ALGORITHMS) {
                int[] values = input.clone();
                algorithm.sort(values);
                System.out.printf("%-16s %s%n", algorithm.name(), Arrays.toString(values));
            }
        } catch (NumberFormatException e) {
            System.out.println("Error: Please enter only whole numbers.");
        }
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
