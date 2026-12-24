// 131-Benchmark.java
// Author: Furkan Yavuz Genç
// Description: Compares the skip list with the maps of the JDK.

package skiplist;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

final class Benchmark {

    private static final int KEYS = 100_000;
    private static final int MILLIS = 400;

    // The operations that all candidates have in common.
    private interface Candidate {
        void put(int key);

        void remove(int key);

        Object get(int key);
    }

    private Benchmark() {
    }

    static void run() {

        System.out.println("\nMillion operations per second (80% get, 10% put, 10% remove)");
        System.out.printf("%8s %18s %18s %22s%n", "Threads", "This skip list", "JDK skip list", "synchronized TreeMap");

        int processors = Runtime.getRuntime().availableProcessors();

        // The first round only warms up the virtual machine.
        measureAll(processors);

        for (int threads = 1; threads <= processors; threads *= 2) {
            double[] results = measureAll(threads);
            System.out.printf(Locale.ROOT, "%8d %18.1f %18.1f %22.1f%n", threads, results[0], results[1], results[2]);
        }
    }

    private static double[] measureAll(int threads) {
        return new double[]{measure(own(), threads), measure(of(new ConcurrentSkipListMap<>()), threads),
                measure(of(Collections.synchronizedMap(new TreeMap<>())), threads)};
    }

    private static double measure(Candidate map, int threadCount) {

        for (int key = 0; key < KEYS; key += 2) {
            map.put(key);
        }

        AtomicLong operations = new AtomicLong();
        CountDownLatch start = new CountDownLatch(1);
        Thread[] threads = new Thread[threadCount];

        for (int i = 0; i < threadCount; i++) {
            threads[i] = Thread.ofPlatform().start(() -> {
                try {
                    start.await();
                } catch (InterruptedException e) {
                    return;
                }
                operations.addAndGet(work(map));
            });
        }

        start.countDown();

        try {
            for (Thread thread : threads) {
                thread.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        return operations.get() / (MILLIS / 1000.0) / 1e6;
    }

    private static long work(Candidate map) {

        ThreadLocalRandom random = ThreadLocalRandom.current();
        long end = System.nanoTime() + MILLIS * 1_000_000L;
        long count = 0;

        while (System.nanoTime() < end) {
            // Reading the clock is slow, so do many operations in between.
            for (int i = 0; i < 100; i++) {
                int key = random.nextInt(KEYS);
                switch (random.nextInt(10)) {
                    case 0 -> map.put(key);
                    case 1 -> map.remove(key);
                    default -> map.get(key);
                }
            }
            count += 100;
        }

        return count;
    }

    private static Candidate own() {

        ConcurrentSkipList<Integer, Integer> list = new ConcurrentSkipList<>();

        return new Candidate() {
            @Override
            public void put(int key) {
                list.put(key, key);
            }

            @Override
            public void remove(int key) {
                list.remove(key);
            }

            @Override
            public Object get(int key) {
                return list.get(key);
            }
        };
    }

    private static Candidate of(Map<Integer, Integer> map) {
        return new Candidate() {
            @Override
            public void put(int key) {
                map.put(key, key);
            }

            @Override
            public void remove(int key) {
                map.remove(key);
            }

            @Override
            public Object get(int key) {
                return map.get(key);
            }
        };
    }
}
