// 131-ConcurrentSkipList.java
// Author: Furkan Yavuz Genç
// Description: A sorted map for many threads that needs no locks.

package skiplist;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicMarkableReference;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.BiPredicate;

/*
 *   level 2:  head ------------------> 30 ------------------> end
 *   level 1:  head ------> 10 -------> 30 ------> 50 -------> end
 *   level 0:  head -> 5 -> 10 -> 20 -> 30 -> 40 -> 50 -> 60 -> end
 *
 * A search starts at the top and goes down when the next key is too large. The
 * heights are random, so no rebalancing is necessary as in a tree. That makes
 * it possible to change the list with single atomic steps (compare and set).
 *
 * The algorithm follows "The Art of Multiprocessor Programming" by Herlihy and
 * Shavit, extended by values that can be replaced.
 */
public final class ConcurrentSkipList<K extends Comparable<K>, V> {

    // Enough for 2^24 keys. Larger lists work too, but get slower.
    private static final int MAX_HEIGHT = 24;

    private final Node<K, V> head = new Node<>(null, null, MAX_HEIGHT);
    private final LongAdder size = new LongAdder();

    // The neighbours of a key on every level.
    private static final class Position<K, V> {

        @SuppressWarnings("unchecked")
        private final Node<K, V>[] before = new Node[MAX_HEIGHT];

        @SuppressWarnings("unchecked")
        private final Node<K, V>[] after = new Node[MAX_HEIGHT];

        // The node with the key, or null
        private Node<K, V> found;
    }

    // ----- Reading -----

    public V get(K key) {
        Node<K, V> node = firstFrom(key);
        return node != null && node.key.compareTo(key) == 0 ? node.value.get() : null;
    }

    public boolean containsKey(K key) {
        return get(key) != null;
    }

    // The entry with the smallest key that is not smaller than the given one.
    public Map.Entry<K, V> ceilingEntry(K key) {
        return firstEntry(firstFrom(key));
    }

    public Map.Entry<K, V> firstEntry() {
        return firstEntry(head.next(0).getReference());
    }

    private Map.Entry<K, V> firstEntry(Node<K, V> start) {
        for (Node<K, V> node = start; node != null; node = node.next(0).getReference()) {
            V value = node.value.get();
            if (value != null) {
                return Map.entry(node.key, value);
            }
        }
        return null;
    }

    // Changes nothing and never waits, no matter what other threads do.
    private Node<K, V> firstFrom(K key) {

        Objects.requireNonNull(key);
        Node<K, V> before = head;
        Node<K, V> current = null;

        for (int level = MAX_HEIGHT - 1; level >= 0; level--) {

            current = skipMarked(before.next(level).getReference(), level);

            while (current != null && current.key.compareTo(key) < 0) {
                before = current;
                current = skipMarked(before.next(level).getReference(), level);
            }
        }

        return current;
    }

    private static <K, V> Node<K, V> skipMarked(Node<K, V> node, int level) {
        while (node != null && node.isMarked(level)) {
            node = node.next(level).getReference();
        }
        return node;
    }

    // Visits all entries with from <= key < to in sorted order. The action
    // returns false to stop. Changes by other threads during the visit may or
    // may not be visible, but nothing is visited twice.
    public void forRange(K from, K to, BiPredicate<? super K, ? super V> action) {
        visit(firstFrom(from), to, action);
    }

    public void forAll(BiPredicate<? super K, ? super V> action) {
        visit(head.next(0).getReference(), null, action);
    }

    private void visit(Node<K, V> start, K to, BiPredicate<? super K, ? super V> action) {
        for (Node<K, V> node = start; node != null; node = node.next(0).getReference()) {
            if (to != null && node.key.compareTo(to) >= 0) {
                return;
            }
            V value = node.value.get();
            if (value != null && !action.test(node.key, value)) {
                return;
            }
        }
    }

    // While other threads work, this number is only a snapshot.
    public int size() {
        return size.intValue();
    }

    // ----- Changing -----

    // Returns the old value, or null.
    public V put(K key, V value) {
        return put(key, value, false);
    }

    // Returns the existing value, or null if the new one was inserted.
    public V putIfAbsent(K key, V value) {
        return put(key, value, true);
    }

    private V put(K key, V value, boolean onlyIfAbsent) {

        Objects.requireNonNull(key);
        Objects.requireNonNull(value);

        while (true) {

            Position<K, V> position = find(key);

            if (position.found == null) {
                if (insert(key, value, position)) {
                    return null;
                }
                // Another thread changed the list here. Search again.
                continue;
            }

            V old = position.found.value.get();

            // null: the node is being removed. The next call of find() helps.
            if (old == null) {
                position.found.markAllLevels();
            } else if (onlyIfAbsent || position.found.value.compareAndSet(old, value)) {
                return old;
            }
        }
    }

    private boolean insert(K key, V value, Position<K, V> position) {

        Node<K, V> node = new Node<>(key, value, randomHeight());

        for (int level = 0; level < node.height(); level++) {
            node.next(level).set(position.after[level], false);
        }

        // This single step decides: now the key exists for all threads.
        if (!position.before[0].next(0).compareAndSet(position.after[0], node, false, false)) {
            return false;
        }

        size.increment();

        // The higher levels are only shortcuts and can follow later.
        for (int level = 1; level < node.height(); level++) {
            if (!link(node, level, position)) {
                break;
            }
        }

        // If the node was removed in the meantime, a shortcut could have been
        // created after the other thread cleaned up.
        if (node.value.get() == null) {
            node.markAllLevels();
            find(key);
        }

        return true;
    }

    // Returns false if the node was removed.
    private boolean link(Node<K, V> node, int level, Position<K, V> position) {

        while (true) {

            Node<K, V> successor = position.after[level];
            Node<K, V> current = node.next(level).getReference();

            // Fails only if the node was marked.
            if (current != successor && !node.next(level).compareAndSet(current, successor, false, false)
                    || node.isMarked(level)) {
                return false;
            }
            if (position.before[level].next(level).compareAndSet(successor, node, false, false)) {
                return true;
            }

            Position<K, V> fresh = find(node.key);

            if (fresh.found != node) {
                return false;
            }

            System.arraycopy(fresh.before, 0, position.before, 0, MAX_HEIGHT);
            System.arraycopy(fresh.after, 0, position.after, 0, MAX_HEIGHT);
        }
    }

    // Returns the removed value, or null.
    public V remove(K key) {

        Node<K, V> node = find(Objects.requireNonNull(key)).found;
        return node == null ? null : remove(node);
    }

    // If several threads remove the same node, only one of them gets the value.
    private V remove(Node<K, V> node) {

        V value = node.value.getAndSet(null);

        if (value != null) {
            size.decrement();
            node.markAllLevels();
            // Searching for the key also unlinks the marked node.
            find(node.key);
        }

        return value;
    }

    // Removes the smallest key. The list can be used as a priority queue.
    public Map.Entry<K, V> pollFirst() {
        for (Node<K, V> node = head.next(0).getReference(); node != null; node = node.next(0).getReference()) {
            V value = remove(node);
            if (value != null) {
                return Map.entry(node.key, value);
            }
        }
        return null;
    }

    // Finds the neighbours on all levels and unlinks marked nodes on the way.
    private Position<K, V> find(K key) {

        while (true) {
            Position<K, V> position = tryFind(key);
            if (position != null) {
                return position;
            }
        }
    }

    // Returns null if another thread was faster and the search must be repeated.
    private Position<K, V> tryFind(K key) {

        Position<K, V> position = new Position<>();
        Node<K, V> before = head;

        for (int level = MAX_HEIGHT - 1; level >= 0; level--) {

            Node<K, V> current = before.next(level).getReference();

            while (current != null) {

                AtomicMarkableReference<Node<K, V>> next = current.next(level);
                Node<K, V> successor = next.getReference();

                if (next.isMarked()) {
                    // A marked reference never changes, so read it again.
                    successor = next.getReference();
                    if (!before.next(level).compareAndSet(current, successor, false, false)) {
                        return null;
                    }
                    current = successor;
                } else if (current.key.compareTo(key) < 0) {
                    before = current;
                    current = successor;
                } else {
                    break;
                }
            }

            position.before[level] = before;
            position.after[level] = current;
        }

        Node<K, V> candidate = position.after[0];
        position.found = candidate != null && candidate.key.compareTo(key) == 0 ? candidate : null;
        return position;
    }

    // Height 1: 50 %, height 2: 25 %, height 3: 12.5 % ...
    private static int randomHeight() {
        int bits = ThreadLocalRandom.current().nextInt();
        return Math.min(MAX_HEIGHT, 1 + Integer.numberOfTrailingZeros(bits));
    }

    // The keys of each level, to make the structure visible.
    public List<List<K>> levels() {

        List<List<K>> levels = new ArrayList<>();

        for (int level = 0; level < MAX_HEIGHT; level++) {
            List<K> keys = new ArrayList<>();
            for (Node<K, V> node = head.next(level).getReference(); node != null;
                 node = node.next(level).getReference()) {
                if (!node.isMarked(level)) {
                    keys.add(node.key);
                }
            }
            if (keys.isEmpty()) {
                break;
            }
            levels.add(keys);
        }

        return levels;
    }
}
