// 073-BinaryHeap.java
// Author: Furkan Yavuz Genç
// Description: A generic binary heap stored in an array. A position map
// allows changing or removing any element quickly.

package heap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

public class BinaryHeap<T> {

    // The children of index i are at 2i + 1 and 2i + 2.
    private final List<T> items = new ArrayList<>();

    // Remembers the index of every element, so that searching is not needed.
    private final Map<T, Integer> positions = new HashMap<>();

    private final Comparator<? super T> order;

    public BinaryHeap(Comparator<? super T> order) {
        this.order = order;
    }

    public int size() {
        return items.size();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public boolean contains(T item) {
        return positions.containsKey(item);
    }

    // Add at the end and move up until the parent is smaller. O(log n)
    public void add(T item) {

        if (contains(item)) {
            throw new IllegalArgumentException("This element is already in the heap.");
        }

        items.add(item);
        positions.put(item, items.size() - 1);
        siftUp(items.size() - 1);
    }

    // The smallest element is always at the top. O(1)
    public T peek() {

        if (isEmpty()) {
            throw new NoSuchElementException("The heap is empty.");
        }

        return items.getFirst();
    }

    public T poll() {
        T top = peek();
        remove(top);
        return top;
    }

    // Replace the element with the last one and repair the order. O(log n)
    public boolean remove(T item) {

        Integer index = positions.get(item);

        if (index == null) {
            return false;
        }

        swap(index, items.size() - 1);
        items.removeLast();
        positions.remove(item);

        if (index < items.size()) {
            repair(index);
        }

        return true;
    }

    // Must be called when the priority of an element has changed.
    public void update(T item) {

        Integer index = positions.get(item);

        if (index == null) {
            throw new NoSuchElementException("This element is not in the heap.");
        }

        repair(index);
    }

    // Repair everything, for example when many priorities have changed. O(n)
    public void rebuild() {
        for (int i = items.size() / 2 - 1; i >= 0; i--) {
            siftDown(i);
        }
    }

    // A sorted copy. The heap itself is only partly sorted.
    public List<T> toSortedList() {
        List<T> copy = new ArrayList<>(items);
        copy.sort(order);
        return copy;
    }

    // Return the elements level by level, to draw the heap as a tree.
    public List<List<T>> levels() {

        List<List<T>> levels = new ArrayList<>();

        for (int start = 0, width = 1; start < items.size(); start += width, width *= 2) {
            levels.add(List.copyOf(items.subList(start, Math.min(start + width, items.size()))));
        }

        return levels;
    }

    // Only one of the two directions is necessary, the other one does nothing.
    private void repair(int index) {
        siftUp(index);
        siftDown(index);
    }

    private void siftUp(int index) {

        while (index > 0) {

            int parent = (index - 1) / 2;

            if (!isSmaller(index, parent)) {
                return;
            }

            swap(index, parent);
            index = parent;
        }
    }

    private void siftDown(int index) {

        while (true) {

            int smallest = index;

            for (int child = 2 * index + 1; child <= 2 * index + 2; child++) {
                if (child < items.size() && isSmaller(child, smallest)) {
                    smallest = child;
                }
            }

            if (smallest == index) {
                return;
            }

            swap(index, smallest);
            index = smallest;
        }
    }

    private boolean isSmaller(int first, int second) {
        return order.compare(items.get(first), items.get(second)) < 0;
    }

    private void swap(int first, int second) {

        T a = items.get(first);
        T b = items.get(second);

        items.set(first, b);
        items.set(second, a);
        positions.put(b, first);
        positions.put(a, second);
    }
}
