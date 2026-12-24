// 084-CacheDemo.java
// Author: Furkan Yavuz Genç
// Description: Shows the library with a slow calculation and typical web
// requests.

package cache;

import java.time.Duration;
import java.util.Locale;
import java.util.Random;

public class CacheDemo {

    public static void main(String[] args) throws InterruptedException {

        System.out.println("===== LRU CACHE DEMO =====");

        LruCache<String, Integer> small = LruCache.<String, Integer>builder(3)
                .expireAfterWrite(Duration.ofMillis(200))
                .onRemoval((key, value, reason) ->
                        System.out.println("   removed " + key + "=" + value + " (" + reason + ")"))
                .build();

        small.put("A", 1);
        small.put("B", 2);
        small.put("C", 3);
        System.out.println("After adding A, B, C : " + small.keys());

        small.get("A");
        System.out.println("After reading A      : " + small.keys());

        small.put("D", 4);
        System.out.println("After adding D       : " + small.keys());

        Thread.sleep(250);
        System.out.println("After 250 ms         : A is " + (small.get("A").isPresent() ? "present" : "expired"));
        System.out.println("Other expired entries: " + small.cleanUp());

        compareCapacities();
    }

    // Few pages are very popular and most pages are rarely opened.
    private static void compareCapacities() {

        System.out.println("\n100,000 requests for 1,000 pages:");

        for (int capacity : new int[]{10, 50, 100, 250, 500}) {

            LruCache<Integer, String> cache = LruCache.<Integer, String>builder(capacity).build();
            Random random = new Random(84);

            for (int i = 0; i < 100_000; i++) {
                int page = (int) (1_000 * Math.pow(random.nextDouble(), 4));
                cache.get(page, number -> "Content of page " + number);
            }

            System.out.printf(Locale.ROOT, "   capacity %3d: hit rate %5.1f%%, %6d evictions%n",
                    capacity, cache.stats().hitRate() * 100, cache.stats().evictions());
        }
    }
}
