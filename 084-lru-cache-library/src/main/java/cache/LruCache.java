// 084-LruCache.java
// Author: Furkan Yavuz Genç
// Description: A thread-safe cache with a fixed size. It removes the entry
// that has not been used for the longest time.

package cache;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;

public final class LruCache<K, V> {

    // The entries form a doubly linked list: most recently used first.
    private static final class Entry<K, V> {

        private final K key;
        private V value;
        private long expiresAt;
        private Entry<K, V> previous;
        private Entry<K, V> next;

        private Entry(K key) {
            this.key = key;
        }
    }

    private final int capacity;
    private final long timeToLiveNanos;
    private final Ticker ticker;
    private final RemovalListener<? super K, ? super V> listener;

    private final Map<K, Entry<K, V>> entries = new HashMap<>();
    private final ReentrantLock lock = new ReentrantLock();

    // This special entry closes the list to a circle. It removes all null checks:
    // head.next is the newest and head.previous the oldest entry.
    private final Entry<K, V> head = new Entry<>(null);

    private long hits;
    private long misses;
    private long evictions;
    private long expirations;

    private LruCache(Builder<K, V> builder) {
        capacity = builder.capacity;
        timeToLiveNanos = builder.timeToLiveNanos;
        ticker = builder.ticker;
        listener = builder.listener;
        head.next = head;
        head.previous = head;
    }

    public static <K, V> Builder<K, V> builder(int capacity) {
        return new Builder<>(capacity);
    }

    public Optional<V> get(K key) {

        List<Runnable> notifications = new ArrayList<>();
        lock.lock();

        try {
            Entry<K, V> entry = findAlive(key, notifications);

            if (entry == null) {
                misses++;
                return Optional.empty();
            }

            hits++;
            unlink(entry);
            linkFirst(entry);
            return Optional.of(entry.value);
        } finally {
            unlockAndNotify(notifications);
        }
    }

    // Return the cached value or calculate and save it.
    // The loader runs without the lock, so slow loaders do not block other
    // threads. Two threads may therefore load the same key at the same time.
    public V get(K key, Function<? super K, ? extends V> loader) {

        Optional<V> cached = get(key);

        if (cached.isPresent()) {
            return cached.get();
        }

        V value = Objects.requireNonNull(loader.apply(key), "The loader returned null.");
        put(key, value);
        return value;
    }

    public void put(K key, V value) {

        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");

        List<Runnable> notifications = new ArrayList<>();
        lock.lock();

        try {
            Entry<K, V> entry = entries.get(key);

            if (entry == null) {
                entry = new Entry<>(key);
                entries.put(key, entry);
            } else {
                note(notifications, entry, RemovalListener.Reason.REPLACED);
                unlink(entry);
            }

            entry.value = value;
            entry.expiresAt = ticker.nanoTime() + timeToLiveNanos;
            linkFirst(entry);

            if (entries.size() > capacity) {
                makeRoom(notifications);
            }
        } finally {
            unlockAndNotify(notifications);
        }
    }

    // Prefer removing expired entries. Otherwise remove the oldest one.
    private void makeRoom(List<Runnable> notifications) {

        Entry<K, V> oldest = head.previous;

        if (isExpired(oldest)) {
            expirations++;
            remove(oldest, RemovalListener.Reason.EXPIRED, notifications);
        } else {
            evictions++;
            remove(oldest, RemovalListener.Reason.EVICTED, notifications);
        }
    }

    public boolean remove(K key) {

        List<Runnable> notifications = new ArrayList<>();
        lock.lock();

        try {
            Entry<K, V> entry = findAlive(key, notifications);

            if (entry == null) {
                return false;
            }

            remove(entry, RemovalListener.Reason.REMOVED, notifications);
            return true;
        } finally {
            unlockAndNotify(notifications);
        }
    }

    // Remove all expired entries now instead of waiting for the next access.
    public int cleanUp() {

        List<Runnable> notifications = new ArrayList<>();
        lock.lock();

        try {
            int removed = 0;

            for (Entry<K, V> entry : List.copyOf(entries.values())) {
                if (isExpired(entry)) {
                    expirations++;
                    removed++;
                    remove(entry, RemovalListener.Reason.EXPIRED, notifications);
                }
            }

            return removed;
        } finally {
            unlockAndNotify(notifications);
        }
    }

    // May include entries that have expired but were not accessed since then.
    public int size() {

        lock.lock();

        try {
            return entries.size();
        } finally {
            lock.unlock();
        }
    }

    // The keys from the most to the least recently used one.
    public List<K> keys() {

        lock.lock();

        try {
            List<K> keys = new ArrayList<>();

            for (Entry<K, V> entry = head.next; entry != head; entry = entry.next) {
                if (!isExpired(entry)) {
                    keys.add(entry.key);
                }
            }

            return keys;
        } finally {
            lock.unlock();
        }
    }

    public CacheStats stats() {

        lock.lock();

        try {
            return new CacheStats(hits, misses, evictions, expirations);
        } finally {
            lock.unlock();
        }
    }

    private Entry<K, V> findAlive(K key, List<Runnable> notifications) {

        Entry<K, V> entry = entries.get(key);

        if (entry != null && isExpired(entry)) {
            expirations++;
            remove(entry, RemovalListener.Reason.EXPIRED, notifications);
            return null;
        }

        return entry;
    }

    // nanoTime can overflow, therefore the difference is compared with zero.
    private boolean isExpired(Entry<K, V> entry) {
        return timeToLiveNanos > 0 && ticker.nanoTime() - entry.expiresAt >= 0;
    }

    private void remove(Entry<K, V> entry, RemovalListener.Reason reason, List<Runnable> notifications) {
        entries.remove(entry.key);
        unlink(entry);
        note(notifications, entry, reason);
    }

    private void linkFirst(Entry<K, V> entry) {
        entry.next = head.next;
        entry.previous = head;
        head.next.previous = entry;
        head.next = entry;
    }

    private void unlink(Entry<K, V> entry) {
        entry.previous.next = entry.next;
        entry.next.previous = entry.previous;
    }

    private void note(List<Runnable> notifications, Entry<K, V> entry, RemovalListener.Reason reason) {
        V value = entry.value;
        notifications.add(() -> listener.onRemoval(entry.key, value, reason));
    }

    // Foreign code never runs while the lock is held. This prevents deadlocks.
    private void unlockAndNotify(List<Runnable> notifications) {
        lock.unlock();
        notifications.forEach(Runnable::run);
    }

    public static final class Builder<K, V> {

        private final int capacity;
        private long timeToLiveNanos;
        private Ticker ticker = System::nanoTime;
        private RemovalListener<? super K, ? super V> listener = (_, _, _) -> { };

        private Builder(int capacity) {

            if (capacity < 1) {
                throw new IllegalArgumentException("The capacity must be at least 1.");
            }

            this.capacity = capacity;
        }

        public Builder<K, V> expireAfterWrite(Duration duration) {

            if (duration.isNegative() || duration.isZero()) {
                throw new IllegalArgumentException("The duration must be positive.");
            }

            timeToLiveNanos = duration.toNanos();
            return this;
        }

        // Tests use their own clock, so they never have to wait.
        public Builder<K, V> ticker(Ticker newTicker) {
            ticker = Objects.requireNonNull(newTicker);
            return this;
        }

        public Builder<K, V> onRemoval(RemovalListener<? super K, ? super V> newListener) {
            listener = Objects.requireNonNull(newListener);
            return this;
        }

        public LruCache<K, V> build() {
            return new LruCache<>(this);
        }
    }
}
