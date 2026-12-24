// 061-Benchmark.java
// Author: Furkan Yavuz Genç
// Description: Measures the running time of the algorithms and checks that
// every result is really sorted.

package benchmark;

import sorting.SortAlgorithm;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class Benchmark {

    private static final int ROUNDS = 5;
    private static final int MAX_QUADRATIC_SIZE = 20_000;

    private final List<SortAlgorithm> algorithms;

    public Benchmark(List<SortAlgorithm> algorithms) {
        this.algorithms = algorithms;
    }

    // Java optimizes code after it has run many times. Without this
    // warm-up the first algorithm would look slower than it is.
    public void warmUp() {

        for (SortAlgorithm algorithm : algorithms) {
            for (int i = 0; i < 300; i++) {
                algorithm.sort(DataPattern.RANDOM.create(1000, i));
            }
        }
    }

    // Print one table: a row for each algorithm, a column for each pattern.
    public void run(int size) {

        System.out.printf("%n%-16s %-11s", size + " values", "Time");
        for (DataPattern pattern : DataPattern.values()) {
            System.out.printf("%14s", pattern.title());
        }
        System.out.println();

        for (SortAlgorithm algorithm : algorithms) {

            System.out.printf("%-16s %-11s", algorithm.name(), algorithm.complexity());

            for (DataPattern pattern : DataPattern.values()) {

                if (algorithm.isQuadratic() && size > MAX_QUADRATIC_SIZE) {
                    System.out.printf("%14s", "skipped");
                } else {
                    double time = measure(algorithm, pattern.create(size, 42));
                    System.out.printf(Locale.ROOT, "%11.3f ms", time);
                }
            }

            System.out.println();
        }
    }

    // The median of several rounds is not disturbed by a single slow round.
    private double measure(SortAlgorithm algorithm, int[] input) {

        int[] expected = input.clone();
        Arrays.sort(expected);

        long[] times = new long[ROUNDS];

        for (int round = 0; round < ROUNDS; round++) {

            int[] values = input.clone();

            long start = System.nanoTime();
            algorithm.sort(values);
            times[round] = System.nanoTime() - start;

            if (!Arrays.equals(values, expected)) {
                throw new IllegalStateException(algorithm.name() + " returned a wrong result.");
            }
        }

        Arrays.sort(times);
        return times[ROUNDS / 2] / 1_000_000.0;
    }
}
