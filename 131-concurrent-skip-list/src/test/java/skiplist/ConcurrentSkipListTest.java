// 131-ConcurrentSkipListTest.java
// Author: Furkan Yavuz Genç
// Description: Compares the list with a TreeMap and tests it with many
// threads.

package skiplist;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(60)
class ConcurrentSkipListTest {

    private static final int THREADS = 8;

    private final ConcurrentSkipList<Integer, Integer> list = new ConcurrentSkipList<>();

    private static <T> List<T> parallel(IntFunction<Callable<T>> task) throws Exception {
        try (ExecutorService pool = Executors.newFixedThreadPool(THREADS)) {
            List<Callable<T>> tasks = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                tasks.add(task.apply(i));
            }
            List<T> results = new ArrayList<>();
            for (Future<T> future : pool.invokeAll(tasks)) {
                results.add(future.get());
            }
            return results;
        }
    }

    // Every level must be sorted and must be part of the level below.
    private void checkStructure() {
        List<List<Integer>> levels = list.levels();
        for (int i = 0; i < levels.size(); i++) {
            List<Integer> keys = levels.get(i);
            assertEquals(keys.stream().distinct().sorted().toList(), keys);
            if (i > 0) {
                assertTrue(Set.copyOf(levels.get(i - 1)).containsAll(keys));
            }
        }
        assertEquals(levels.isEmpty() ? 0 : levels.getFirst().size(), list.size());
    }

    @Test
    void behavesLikeATreeMap() {

        TreeMap<Integer, Integer> expected = new TreeMap<>();
        Random random = new Random(131);

        for (int i = 0; i < 200_000; i++) {
            int key = random.nextInt(500);
            switch (random.nextInt(8)) {
                case 0, 1 -> assertEquals(expected.put(key, i), list.put(key, i));
                case 2 -> assertEquals(expected.putIfAbsent(key, i), list.putIfAbsent(key, i));
                case 3, 4 -> assertEquals(expected.remove(key), list.remove(key));
                case 5 -> assertEquals(expected.get(key), list.get(key));
                case 6 -> assertEquals(expected.ceilingEntry(key), list.ceilingEntry(key));
                default -> {
                    if (random.nextInt(20) == 0) {
                        assertEquals(expected.pollFirstEntry(), list.pollFirst());
                    }
                }
            }
            assertEquals(expected.size(), list.size());
        }

        List<Integer> keys = new ArrayList<>();
        list.forRange(100, 300, (key, _) -> keys.add(key));
        assertEquals(List.copyOf(expected.subMap(100, 300).keySet()), keys);
        assertEquals(expected.firstEntry(), list.firstEntry());
        checkStructure();
    }

    @Test
    void anEmptyListHasNoEntries() {
        assertNull(list.firstEntry());
        assertNull(list.pollFirst());
        assertNull(list.ceilingEntry(5));
        assertNull(list.remove(5));
    }

    @Test
    void visitsCanBeStopped() {
        list.put(1, 1);
        list.put(2, 2);
        List<Integer> keys = new ArrayList<>();
        list.forAll((key, _) -> {
            keys.add(key);
            return false;
        });
        assertEquals(List.of(1), keys);
    }

    // Each thread owns some keys, so it knows exactly what every call must
    // return. All keys are neighbours of keys from other threads.
    @RepeatedTest(5)
    void threadsDoNotDisturbEachOther() throws Exception {

        List<Map<Integer, Integer>> results = parallel(thread -> () -> {
            Map<Integer, Integer> own = new TreeMap<>();
            Random random = new Random(thread);
            for (int i = 0; i < 100_000; i++) {
                int key = random.nextInt(40) * THREADS + thread;
                switch (random.nextInt(4)) {
                    case 0 -> assertEquals(own.put(key, i), list.put(key, i));
                    case 1 -> assertEquals(own.putIfAbsent(key, i), list.putIfAbsent(key, i));
                    case 2 -> assertEquals(own.remove(key), list.remove(key));
                    default -> assertEquals(own.get(key), list.get(key));
                }
            }
            return own;
        });

        Map<Integer, Integer> expected = new TreeMap<>();
        results.forEach(expected::putAll);
        Map<Integer, Integer> actual = new TreeMap<>();
        list.forAll((key, value) -> actual.put(key, value) == null);
        assertEquals(expected, actual);
        checkStructure();
    }

    // All threads fight for a few keys. Every value that was inserted must
    // leave the list exactly once: replaced, removed or still there.
    @RepeatedTest(5)
    void noValueIsLostOrReturnedTwice() throws Exception {

        AtomicLong nextValue = new AtomicLong();
        ConcurrentSkipList<Integer, Long> shared = new ConcurrentSkipList<>();
        Set<Long> returned = ConcurrentHashMap.newKeySet();

        parallel(_ -> () -> {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            for (int i = 0; i < 100_000; i++) {
                int key = random.nextInt(6);
                Long value = switch (random.nextInt(5)) {
                    case 0, 1 -> shared.put(key, nextValue.getAndIncrement());
                    case 2 -> {
                        var first = shared.pollFirst();
                        yield first == null ? null : first.getValue();
                    }
                    default -> shared.remove(key);
                };
                assertTrue(value == null || returned.add(value), "returned twice: " + value);
            }
            return null;
        });

        shared.forAll((_, value) -> {
            assertTrue(returned.add(value));
            return true;
        });
        assertEquals(nextValue.get(), returned.size());
    }

    // putIfAbsent + remove form a simple lock: one owner at any time.
    @Test
    void onlyOneThreadCanInsertAKey() throws Exception {
        AtomicBoolean owned = new AtomicBoolean();
        parallel(thread -> () -> {
            for (int i = 0; i < 100_000; i++) {
                if (list.putIfAbsent(7, thread) == null) {
                    assertTrue(owned.compareAndSet(false, true));
                    owned.set(false);
                    assertEquals(thread, list.remove(7));
                }
            }
            return null;
        });
        assertEquals(0, list.size());
    }

    // Keys that are never removed must always be found, although their
    // neighbours come and go.
    @Test
    void stableKeysAreAlwaysVisible() throws Exception {

        for (int key = 0; key < 200; key += 2) {
            list.put(key, key);
        }

        parallel(thread -> () -> {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            for (int i = 0; i < 60_000; i++) {
                int key = random.nextInt(100) * 2;
                if (thread % 2 == 0) {
                    list.put(key + 1, key);
                    list.remove(random.nextInt(100) * 2 + 1);
                } else {
                    assertNotNull(list.get(key));
                    assertEquals(key, list.ceilingEntry(key).getKey());
                    if (i % 200 == 0) {
                        int[] state = {0, -1};
                        list.forAll((k, _) -> {
                            assertTrue(k > state[1], "not sorted");
                            state[1] = k;
                            state[0] += k % 2 == 0 ? 1 : 0;
                            return true;
                        });
                        assertEquals(100, state[0]);
                    }
                }
            }
            return null;
        });
        checkStructure();
    }
}
