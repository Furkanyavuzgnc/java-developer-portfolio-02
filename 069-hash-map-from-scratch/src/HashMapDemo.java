// 069-HashMapDemo.java
// Author: Furkan Yavuz Genç
// Description: Shows how the hash map works inside: buckets, collisions,
// resizing and the effect of a bad hashCode method.

import map.CustomHashMap;

import java.util.Locale;
import java.util.Scanner;

public class HashMapDemo {

    // All keys get the same hash code, so everything lands in one bucket.
    private record BadKey(int number) {

        @Override
        public int hashCode() {
            return 42;
        }
    }

    private record GoodKey(int number) {
    }

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);
        CustomHashMap<String, String> map = new CustomHashMap<>();

        System.out.println("===== HASH MAP FROM SCRATCH =====");
        showHelp();

        while (true) {

            System.out.print("\n> ");

            if (!scanner.hasNextLine()) {
                break;
            }

            String line = scanner.nextLine().trim();
            String[] parts = line.split("\\s+", 3);

            if (parts[0].equals("exit")) {
                break;
            }

            // Commands with a missing key or value are answered with the help text.
            int needed = switch (parts[0]) {
                case "put" -> 3;
                case "get", "remove", "count" -> 2;
                default -> 1;
            };

            if (parts.length < needed) {
                System.out.println("Something is missing. Type 'help'.");
                continue;
            }

            switch (parts[0]) {
                case "put" -> {
                    String old = map.put(parts[1], parts[2]);
                    System.out.println(old == null ? "Added." : "Replaced the old value " + old + ".");
                }
                case "get" -> System.out.println(map.getOrDefault(parts[1], "(not found)"));
                case "remove" -> {
                    String old = map.remove(parts[1]);
                    System.out.println(old == null ? "Not found." : "Removed " + old + ".");
                }
                case "show" -> {
                    System.out.print(map.drawBuckets());
                    printStatistics(map.statistics());
                }
                case "fill" -> fill(map);
                case "count" -> countWords(line.substring(parts[0].length()).trim());
                case "collisions" -> compareHashCodes();
                case "help" -> showHelp();
                default -> System.out.println("Unknown command. Type 'help'.");
            }
        }

        System.out.println("Goodbye!");
    }

    private static void showHelp() {

        System.out.println("""
                Commands:
                  put <key> <value>    get <key>    remove <key>
                  show                 draw all buckets
                  fill                 add 20 entries and watch the map grow
                  count <text>         count words with merge()
                  collisions           compare a good and a bad hashCode
                  help, exit""");
    }

    private static void fill(CustomHashMap<String, String> map) {

        int resizes = map.statistics().resizes();

        for (int i = 1; i <= 20; i++) {

            map.put("key" + i, "v" + i);

            if (map.statistics().resizes() > resizes) {
                resizes = map.statistics().resizes();
                System.out.println("The map grew to " + map.statistics().capacity()
                        + " buckets at entry " + map.size() + ".");
            }
        }

        printStatistics(map.statistics());
    }

    private static void countWords(String text) {

        CustomHashMap<String, Integer> counts = new CustomHashMap<>();

        for (String word : text.toLowerCase(Locale.ROOT).split("\\s+")) {
            counts.merge(word, 1, Integer::sum);
        }

        System.out.println(counts);
    }

    // The same work with both key types. Only the hash code is different.
    private static void compareHashCodes() {

        int amount = 5_000;

        CustomHashMap<GoodKey, Integer> good = new CustomHashMap<>();
        long start = System.nanoTime();
        for (int i = 0; i < amount; i++) {
            good.put(new GoodKey(i), i);
        }
        long goodTime = System.nanoTime() - start;

        CustomHashMap<BadKey, Integer> bad = new CustomHashMap<>();
        start = System.nanoTime();
        for (int i = 0; i < amount; i++) {
            bad.put(new BadKey(i), i);
        }
        long badTime = System.nanoTime() - start;

        System.out.printf(Locale.ROOT, "Good hashCode: %8.2f ms%n", goodTime / 1_000_000.0);
        printStatistics(good.statistics());
        System.out.printf(Locale.ROOT, "Bad hashCode : %8.2f ms%n", badTime / 1_000_000.0);
        printStatistics(bad.statistics());
    }

    private static void printStatistics(CustomHashMap.Statistics statistics) {

        System.out.printf(Locale.ROOT,
                "  %d entries, %d of %d buckets used, load %.2f, longest chain %d, resized %d times%n",
                statistics.size(), statistics.usedBuckets(), statistics.capacity(),
                statistics.loadFactor(), statistics.longestChain(), statistics.resizes());
    }
}
