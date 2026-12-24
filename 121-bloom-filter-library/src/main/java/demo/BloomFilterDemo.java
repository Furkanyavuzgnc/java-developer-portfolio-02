// 121-BloomFilterDemo.java
// Author: Furkan Yavuz Genç
// Description: Shows typical uses: saving memory and avoiding slow lookups.

package demo;

import bloom.BloomFilter;
import bloom.Funnel;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class BloomFilterDemo {

    private static final int USERS = 1_000_000;

    public static void main(String[] args) {

        System.out.println("===== BLOOM FILTER =====");
        compareErrorRates();
        avoidLookups();
    }

    private static void compareErrorRates() {

        System.out.printf("%nOne million user names, then one million unknown names:%n%n%-12s %8s %8s %14s %14s%n",
                "Error rate", "KB", "Hashes", "Wrong answers", "Measured");

        for (double errorRate : new double[]{0.1, 0.01, 0.001}) {

            BloomFilter<String> filter = BloomFilter.create(Funnel.strings(), USERS, errorRate);

            for (int i = 0; i < USERS; i++) {
                filter.add("user" + i);
            }

            int wrong = 0;

            for (int i = 0; i < USERS; i++) {
                if (filter.mightContain("unknown" + i)) {
                    wrong++;
                }
            }

            System.out.printf(Locale.ROOT, "%-12s %8d %8d %14d %13.3f%%%n", errorRate, filter.bits() / 8 / 1024,
                    filter.hashes(), wrong, 100.0 * wrong / USERS);
        }

        System.out.println("\nA HashSet with the same names needs more than 50,000 KB.");
    }

    // The filter answers most questions about unknown keys, so the slow
    // storage is seldom needed.
    private static void avoidLookups() {

        Map<Long, String> slowStorage = new HashMap<>();
        BloomFilter<Long> filter = BloomFilter.create(Funnel.longs(), 10_000, 0.01);

        for (long id = 0; id < 10_000; id++) {
            slowStorage.put(id * 7, "Record " + id);
            filter.add(id * 7);
        }

        int lookups = 0;
        int found = 0;

        for (long id = 0; id < 70_000; id++) {
            if (filter.mightContain(id)) {
                lookups++;
                if (slowStorage.containsKey(id)) {
                    found++;
                }
            }
        }

        System.out.println("\n70,000 questions to a slow storage with 10,000 records:");
        System.out.println("  " + (70_000 - lookups) + " were answered by the filter alone.");
        System.out.println("  " + lookups + " needed the storage, " + found + " records were found.");
        System.out.println("  The filter estimates its size as " + filter.estimatedSize() + ".");
    }
}
