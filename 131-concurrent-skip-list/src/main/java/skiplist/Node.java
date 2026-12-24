// 131-Node.java
// Author: Furkan Yavuz Genç
// Description: An element of the list. It is part of one or more levels.

package skiplist;

import java.util.concurrent.atomic.AtomicMarkableReference;
import java.util.concurrent.atomic.AtomicReference;

/*
 * A node is removed in three steps, and every thread may help with the last one:
 *
 *   1. The value becomes null. From this moment on, the key does not exist.
 *   2. The references to the next nodes are marked, so nobody can insert
 *      something behind this node any more.
 *   3. The previous nodes skip this node.
 */
final class Node<K, V> {

    final K key;

    // null = removed
    final AtomicReference<V> value;

    // next[0] is the complete list, higher levels skip many nodes. The mark and
    // the reference are always changed together in one atomic step.
    private final AtomicMarkableReference<Node<K, V>>[] next;

    @SuppressWarnings("unchecked")
    Node(K key, V value, int height) {
        this.key = key;
        this.value = new AtomicReference<>(value);
        // Java cannot create arrays of generic types.
        this.next = new AtomicMarkableReference[height];
        for (int i = 0; i < height; i++) {
            next[i] = new AtomicMarkableReference<>(null, false);
        }
    }

    int height() {
        return next.length;
    }

    AtomicMarkableReference<Node<K, V>> next(int level) {
        return next[level];
    }

    boolean isMarked(int level) {
        return next[level].isMarked();
    }

    // From the top to the bottom: a node without a mark on a high level is
    // certainly still part of the lowest level.
    void markAllLevels() {
        for (int level = next.length - 1; level >= 0; level--) {
            Node<K, V> successor = next[level].getReference();
            while (!next[level].isMarked()) {
                next[level].compareAndSet(successor, successor, false, true);
                successor = next[level].getReference();
            }
        }
    }
}
