// 069-CustomHashMap.java
// Author: Furkan Yavuz Genç
// Description: A hash map with separate chaining. It grows when it becomes
// too full and shrinks when it becomes too empty.

package map;

import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.function.BiFunction;

public class CustomHashMap<K, V> implements Iterable<CustomHashMap.Entry<K, V>> {

    private static final int MIN_CAPACITY = 16;

    // Grow above 75 percent and shrink below 20 percent.
    private static final double MAX_LOAD = 0.75;
    private static final double MIN_LOAD = 0.20;

    // Entries with the same bucket form a linked chain.
    public static final class Entry<K, V> {

        private final K key;
        private final int hash;
        private V value;
        private Entry<K, V> next;

        private Entry(K key, int hash, V value, Entry<K, V> next) {
            this.key = key;
            this.hash = hash;
            this.value = value;
            this.next = next;
        }

        public K key() {
            return key;
        }

        public V value() {
            return value;
        }
    }

    // Facts about the inside of the map, for the demo.
    public record Statistics(int size, int capacity, int usedBuckets, int longestChain, int resizes) {

        public double loadFactor() {
            return (double) size / capacity;
        }
    }

    private Entry<K, V>[] buckets = createBuckets(MIN_CAPACITY);
    private int size;
    private int resizes;
    private int changes;

    // Generic arrays cannot be created directly in Java. The cast is safe,
    // because only this class can write to the array.
    @SuppressWarnings("unchecked")
    private static <K, V> Entry<K, V>[] createBuckets(int capacity) {
        return (Entry<K, V>[]) new Entry<?, ?>[capacity];
    }

    // Many hash codes only differ in their upper bits, but the bucket index
    // uses the lower ones. Mixing both halves avoids unnecessary collisions.
    private static int hash(Object key) {
        int code = Objects.hashCode(key);
        return code ^ (code >>> 16);
    }

    // The capacity is a power of two, so this mask works like "hash % capacity"
    // but is faster and never negative.
    private static int indexFor(int hash, int capacity) {
        return hash & (capacity - 1);
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    // Store a value and return the old one, or null for a new key.
    public V put(K key, V value) {

        Entry<K, V> entry = find(key);

        if (entry != null) {
            V old = entry.value;
            entry.value = value;
            return old;
        }

        if (size + 1 > buckets.length * MAX_LOAD) {
            resize(buckets.length * 2);
        }

        int hash = hash(key);
        int index = indexFor(hash, buckets.length);

        // The new entry becomes the first one of its chain.
        buckets[index] = new Entry<>(key, hash, value, buckets[index]);
        size++;
        changes++;
        return null;
    }

    public V get(K key) {
        return getOrDefault(key, null);
    }

    public V getOrDefault(K key, V fallback) {
        Entry<K, V> entry = find(key);
        return entry == null ? fallback : entry.value;
    }

    public boolean containsKey(K key) {
        return find(key) != null;
    }

    // Combine a new value with an existing one, for example to count words.
    public V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> combine) {

        Entry<K, V> entry = find(key);

        if (entry == null) {
            put(key, value);
            return value;
        }

        entry.value = combine.apply(entry.value, value);
        return entry.value;
    }

    // Remove a key and return its value, or null if it does not exist.
    public V remove(K key) {

        int hash = hash(key);
        int index = indexFor(hash, buckets.length);
        Entry<K, V> previous = null;

        for (Entry<K, V> entry = buckets[index]; entry != null; entry = entry.next) {

            if (matches(entry, hash, key)) {

                if (previous == null) {
                    buckets[index] = entry.next;
                } else {
                    previous.next = entry.next;
                }

                size--;
                changes++;

                if (buckets.length > MIN_CAPACITY && size < buckets.length * MIN_LOAD) {
                    resize(buckets.length / 2);
                }

                return entry.value;
            }

            previous = entry;
        }

        return null;
    }

    public void clear() {
        buckets = createBuckets(MIN_CAPACITY);
        size = 0;
        changes++;
    }

    public List<K> keys() {

        List<K> keys = new ArrayList<>(size);

        for (Entry<K, V> entry : this) {
            keys.add(entry.key);
        }

        return keys;
    }

    private Entry<K, V> find(K key) {

        int hash = hash(key);

        for (Entry<K, V> entry = buckets[indexFor(hash, buckets.length)]; entry != null; entry = entry.next) {
            if (matches(entry, hash, key)) {
                return entry;
            }
        }

        return null;
    }

    // Comparing the saved hash first avoids many slow equals() calls.
    private boolean matches(Entry<K, V> entry, int hash, K key) {
        return entry.hash == hash && Objects.equals(entry.key, key);
    }

    // Move all entries to a new array. The bucket of a key depends on the
    // capacity, so every entry gets a new position.
    private void resize(int capacity) {

        Entry<K, V>[] old = buckets;
        buckets = createBuckets(capacity);

        for (Entry<K, V> chain : old) {

            Entry<K, V> entry = chain;

            while (entry != null) {
                Entry<K, V> next = entry.next;
                int index = indexFor(entry.hash, capacity);
                entry.next = buckets[index];
                buckets[index] = entry;
                entry = next;
            }
        }

        resizes++;
    }

    public Statistics statistics() {

        int used = 0;
        int longest = 0;

        for (Entry<K, V> chain : buckets) {

            int length = 0;

            for (Entry<K, V> entry = chain; entry != null; entry = entry.next) {
                length++;
            }

            used += length > 0 ? 1 : 0;
            longest = Math.max(longest, length);
        }

        return new Statistics(size, buckets.length, used, longest, resizes);
    }

    // Draw the buckets, for example "[ 3] anna=5 -> ben=2".
    public String drawBuckets() {

        StringBuilder text = new StringBuilder();

        for (int i = 0; i < buckets.length; i++) {

            StringJoiner chain = new StringJoiner(" -> ");

            for (Entry<K, V> entry = buckets[i]; entry != null; entry = entry.next) {
                chain.add(entry.key + "=" + entry.value);
            }

            text.append(String.format("[%2d] %s%n", i, chain));
        }

        return text.toString();
    }

    @Override
    public Iterator<Entry<K, V>> iterator() {
        return new EntryIterator();
    }

    private class EntryIterator implements Iterator<Entry<K, V>> {

        private final int expectedChanges = changes;
        private int bucket = -1;
        private Entry<K, V> next;

        private EntryIterator() {
            findNext();
        }

        // Continue in the chain, or go to the next bucket that is not empty.
        private void findNext() {

            next = next == null ? null : next.next;

            while (next == null && ++bucket < buckets.length) {
                next = buckets[bucket];
            }
        }

        @Override
        public boolean hasNext() {
            return next != null;
        }

        @Override
        public Entry<K, V> next() {

            if (expectedChanges != changes) {
                throw new ConcurrentModificationException("The map was changed during the loop.");
            }
            if (next == null) {
                throw new NoSuchElementException("There are no more entries.");
            }

            Entry<K, V> current = next;
            findNext();
            return current;
        }
    }

    @Override
    public String toString() {

        StringJoiner text = new StringJoiner(", ", "{", "}");

        for (Entry<K, V> entry : this) {
            text.add(entry.key + "=" + entry.value);
        }

        return text.toString();
    }
}
