// 084-LruCacheTest.java
// Author: Furkan Yavuz Genç
// Description: Unit tests for the order, expiry, statistics and thread
// safety of the cache.

package cache;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LruCacheTest {

    private final AtomicLong clock = new AtomicLong();
    private final List<String> removed = new ArrayList<>();

    private LruCache<String, Integer> create(int capacity) {
        return LruCache.<String, Integer>builder(capacity)
                .expireAfterWrite(Duration.ofNanos(100))
                .ticker(clock::get)
                .onRemoval((key, value, reason) -> removed.add(key + value + reason))
                .build();
    }

    @Test
    void removesTheLeastRecentlyUsedEntry() {

        LruCache<String, Integer> cache = create(2);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.get("a");
        cache.put("c", 3);

        assertEquals(List.of("c", "a"), cache.keys());
        assertEquals(List.of("b2EVICTED"), removed);
    }

    @Test
    void replacingAValueKeepsTheSize() {

        LruCache<String, Integer> cache = create(2);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.put("a", 10);

        assertEquals(2, cache.size());
        assertEquals(10, cache.get("a").orElseThrow());
        assertEquals(List.of("a1REPLACED"), removed);
    }

    @Test
    void entriesExpireAfterWriting() {

        LruCache<String, Integer> cache = create(2);
        cache.put("a", 1);

        clock.set(99);
        assertTrue(cache.get("a").isPresent());

        // Reading does not extend the life of an entry.
        clock.set(100);
        assertTrue(cache.get("a").isEmpty());
        assertEquals(List.of("a1EXPIRED"), removed);
        assertEquals(new CacheStats(1, 1, 0, 1), cache.stats());
    }

    @Test
    void writingAgainStartsANewLifetime() {

        LruCache<String, Integer> cache = create(2);
        cache.put("a", 1);
        clock.set(60);
        cache.put("a", 2);
        clock.set(150);

        assertEquals(2, cache.get("a").orElseThrow());
    }

    @Test
    void worksWhenTheClockOverflows() {

        clock.set(Long.MAX_VALUE - 50);
        LruCache<String, Integer> cache = create(2);
        cache.put("a", 1);

        assertTrue(cache.get("a").isPresent());
        clock.addAndGet(100);
        assertTrue(cache.get("a").isEmpty());
    }

    @Test
    void cleanUpRemovesOnlyExpiredEntries() {

        LruCache<String, Integer> cache = create(5);
        cache.put("a", 1);
        cache.put("b", 2);
        clock.set(50);
        cache.put("c", 3);
        clock.set(120);

        assertEquals(2, cache.cleanUp());
        assertEquals(List.of("c"), cache.keys());
    }

    @Test
    void removeReportsWhetherAnEntryExisted() {

        LruCache<String, Integer> cache = create(2);
        cache.put("a", 1);

        assertTrue(cache.remove("a"));
        assertFalse(cache.remove("a"));
        assertEquals(0, cache.size());
    }

    @Test
    void loaderRunsOnlyForMissingValues() {

        LruCache<String, Integer> cache = create(2);
        assertEquals(3, cache.get("abc", String::length));

        // This loader would fail, but it must not be called.
        assertEquals(3, cache.get("abc", _ -> {
            throw new IllegalStateException();
        }));
        assertEquals(0.5, cache.stats().hitRate());
    }

    @Test
    void rejectsInvalidArguments() {

        assertThrows(IllegalArgumentException.class, () -> LruCache.builder(0));
        assertThrows(IllegalArgumentException.class,
                () -> LruCache.builder(1).expireAfterWrite(Duration.ZERO));
        assertThrows(NullPointerException.class, () -> create(1).put("a", null));
        assertThrows(NullPointerException.class, () -> create(1).get("a", _ -> null));
    }

    // LinkedHashMap with access order is an LRU cache too, so both must agree.
    @Test
    void behavesLikeALinkedHashMap() {

        LruCache<Integer, Integer> cache = LruCache.<Integer, Integer>builder(20).build();
        Map<Integer, Integer> expected = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Integer, Integer> eldest) {
                return size() > 20;
            }
        };
        Random random = new Random(1);

        for (int i = 0; i < 50_000; i++) {

            int key = random.nextInt(40);

            switch (random.nextInt(5)) {
                case 0, 1 -> {
                    cache.put(key, i);
                    expected.put(key, i);
                }
                case 2 -> assertEquals(expected.remove(key) != null, cache.remove(key));
                default -> assertEquals(expected.get(key), cache.get(key).orElse(null));
            }

            assertEquals(new ArrayList<>(expected.keySet()).reversed(), cache.keys());
        }
    }

    @Test
    @Timeout(20)
    void staysConsistentWithManyThreads() {

        LruCache<Integer, Integer> cache = LruCache.<Integer, Integer>builder(100).build();

        // close() waits until all tasks are finished.
        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            for (int task = 0; task < 8; task++) {
                int seed = task;
                executor.submit(() -> {
                    Random random = new Random(seed);
                    for (int i = 0; i < 20_000; i++) {
                        int key = random.nextInt(300);
                        cache.get(key, number -> number * 2);
                    }
                });
            }
        }

        assertEquals(160_000, cache.stats().hits() + cache.stats().misses());
        assertEquals(100, cache.size());
        cache.keys().forEach(key -> assertEquals(key * 2, cache.get(key).orElseThrow()));
    }

    // A listener that uses the cache again must not cause a deadlock.
    @Test
    @Timeout(5)
    void listenersMayUseTheCache() {

        List<Integer> sizes = new ArrayList<>();
        List<LruCache<String, Integer>> holder = new ArrayList<>();

        holder.add(LruCache.<String, Integer>builder(1)
                .onRemoval((_, _, _) -> sizes.add(holder.getFirst().size()))
                .build());

        holder.getFirst().put("a", 1);
        holder.getFirst().put("b", 2);
        assertEquals(List.of(1), sizes);
    }
}
