// 131-SkipListApp.java
// Author: Furkan Yavuz Genç
// Description: Shows the structure of a list and starts the benchmark.

package skiplist;

import java.util.List;

public class SkipListApp {

    public static void main(String[] args) throws InterruptedException {

        System.out.println("===== CONCURRENT SKIP LIST =====");

        ConcurrentSkipList<Integer, String> list = new ConcurrentSkipList<>();

        // Four threads insert different keys at the same time.
        Thread[] threads = new Thread[4];
        for (int i = 0; i < threads.length; i++) {
            int first = i;
            threads[i] = Thread.ofPlatform().start(() -> {
                for (int key = first; key < 24; key += 4) {
                    list.put(key * 4 + 1, "value " + key);
                }
            });
        }
        for (Thread thread : threads) {
            thread.join();
        }

        print(list);
        System.out.println("\nEntries from 20 to 40:");
        list.forRange(20, 40, (key, value) -> {
            System.out.println("  " + key + " = " + value);
            return true;
        });
        System.out.println("First key from 50: " + list.ceilingEntry(50).getKey());

        Benchmark.run();
    }

    private static void print(ConcurrentSkipList<Integer, String> list) {

        List<List<Integer>> levels = list.levels();

        for (int level = levels.size() - 1; level >= 0; level--) {
            StringBuilder line = new StringBuilder("level " + level + ": ");
            for (int key : levels.getFirst()) {
                line.append(levels.get(level).contains(key) ? String.format("%3d", key) : " --");
            }
            System.out.println(line);
        }
    }
}
