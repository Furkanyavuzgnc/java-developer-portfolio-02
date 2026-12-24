// 104-BoundedQueue.java
// Author: Furkan Yavuz Genç
// Description: A queue with a limited size, built with synchronized, wait
// and notifyAll.

package pool;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

class BoundedQueue<T> {

    private final Deque<T> items = new ArrayDeque<>();
    private final int capacity;
    private boolean closed;

    BoundedQueue(int capacity) {

        if (capacity < 1) {
            throw new IllegalArgumentException("The capacity must be at least 1.");
        }

        this.capacity = capacity;
    }

    // Returns false when the queue is full or closed.
    synchronized boolean offer(T item) {

        if (closed || items.size() >= capacity) {
            return false;
        }

        items.addLast(item);
        notifyAll();
        return true;
    }

    // Wait until there is space. Returns false when the queue was closed.
    synchronized boolean put(T item) throws InterruptedException {

        // Always wait in a loop: a thread can wake up without a reason, or
        // another thread was faster and has already taken the free place.
        while (!closed && items.size() >= capacity) {
            wait();
        }

        return offer(item);
    }

    // Wait for the next item. Returns null when the queue is closed and empty,
    // or when the time is over. A time of 0 means: wait without a limit.
    synchronized T take(long millis) throws InterruptedException {

        long deadline = System.nanoTime() + millis * 1_000_000;

        while (items.isEmpty() && !closed) {

            if (millis == 0) {
                wait();
                continue;
            }

            long remaining = (deadline - System.nanoTime()) / 1_000_000;

            if (remaining <= 0) {
                return null;
            }

            wait(remaining);
        }

        T item = items.pollFirst();
        // Wake up producers that wait for a free place.
        notifyAll();
        return item;
    }

    // Accept no new items. The existing ones can still be taken.
    synchronized void close() {
        closed = true;
        notifyAll();
    }

    // Remove and return everything that is still waiting.
    synchronized List<T> drain() {
        List<T> rest = new ArrayList<>(items);
        items.clear();
        notifyAll();
        return rest;
    }

    synchronized boolean isEmpty() {
        return items.isEmpty();
    }

    synchronized int size() {
        return items.size();
    }
}
