// 119-StringSearchApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu.

import benchmark.Benchmark;
import benchmark.Scenario;
import search.BoyerMoore;
import search.IndexOfSearch;
import search.KnuthMorrisPratt;
import search.Matches;
import search.NaiveSearch;
import search.RabinKarp;
import search.StringSearcher;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class StringSearchApp {

    private static final List<StringSearcher> SEARCHERS = List.of(new NaiveSearch(), new KnuthMorrisPratt(),
            new BoyerMoore(), new RabinKarp(), new IndexOfSearch());

    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {

        System.out.println("===== STRING SEARCH BENCHMARK =====");

        try {
            while (true) {

                System.out.println("\n1. Search in Your Own Text");
                System.out.println("2. Run the Benchmark");
                System.out.println("3. Exit");
                System.out.print("Enter your choice: ");

                switch (scanner.nextLine().trim()) {
                    case "1" -> searchText();
                    case "2" -> runBenchmark();
                    case "3" -> {
                        System.out.println("Goodbye!");
                        return;
                    }
                    default -> System.out.println("Invalid choice! Please select 1-3.");
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }
    }

    private static void searchText() {

        System.out.print("Text: ");
        String text = scanner.nextLine();
        System.out.print("Pattern: ");
        String pattern = scanner.nextLine();

        if (pattern.isEmpty()) {
            System.out.println("The pattern must not be empty.");
            return;
        }

        for (StringSearcher searcher : SEARCHERS) {
            System.out.printf("%-20s %s%n", searcher.name(),
                    Arrays.toString(searcher.find(text, pattern).toArray()));
        }
    }

    private static void runBenchmark() {

        int size = readSize();
        System.out.println("\nTime in milliseconds (median). The results depend on the computer.");

        for (Scenario scenario : Scenario.all(size)) {

            Matches expected = SEARCHERS.getLast().find(scenario.text(), scenario.pattern());
            System.out.println("\n" + scenario.title() + " (" + expected.size() + " matches)");

            for (StringSearcher searcher : SEARCHERS) {
                System.out.printf(Locale.ROOT, "  %-20s %10.3f%n", searcher.name(),
                        Benchmark.medianMillis(searcher, scenario));
            }
        }
    }

    private static int readSize() {

        while (true) {

            System.out.print("Text size in thousand characters (1-5000, empty = 1000): ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                return 1_000_000;
            }
            if (input.matches("\\d{1,4}") && Integer.parseInt(input) >= 1 && Integer.parseInt(input) <= 5000) {
                return Integer.parseInt(input) * 1000;
            }

            System.out.println("Please enter a number from 1 to 5000.");
        }
    }
}
