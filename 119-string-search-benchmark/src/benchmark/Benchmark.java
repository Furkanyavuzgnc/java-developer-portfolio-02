// 119-Benchmark.java
// Author: Furkan Yavuz Genç
// Description: Measures the time of a search. For exact measurements a tool
// such as JMH would be necessary.

package benchmark;

import search.StringSearcher;

import java.util.Arrays;

public final class Benchmark {

    // The first runs are slow, because the JVM has not yet compiled the code.
    private static final int WARMUP = 5;
    private static final int RUNS = 7;

    // Using the results prevents the JVM from removing the "useless" search.
    private static volatile int sink;

    private Benchmark() {
    }

    // The median ignores single slow runs, for example during garbage collection.
    public static double medianMillis(StringSearcher searcher, Scenario scenario) {

        for (int i = 0; i < WARMUP; i++) {
            sink = searcher.find(scenario.text(), scenario.pattern()).size();
        }

        long[] times = new long[RUNS];

        for (int i = 0; i < RUNS; i++) {
            long start = System.nanoTime();
            sink = searcher.find(scenario.text(), scenario.pattern()).size();
            times[i] = System.nanoTime() - start;
        }

        Arrays.sort(times);
        return times[RUNS / 2] / 1e6;
    }
}
