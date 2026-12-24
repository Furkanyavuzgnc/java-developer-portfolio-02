// 060-CustomLinkedList.java
// Author: Furkan Yavuz Genç
// Description: A generic doubly linked list written from scratch. It
// supports adding, removing and searching at every position, a fail-fast
// iterator and merge sort.

package list;

import java.util.Comparator;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.StringJoiner;

public class CustomLinkedList<T> implements Iterable<T> {

    // A node knows its value and both neighbours.
    private static class Node<T> {

        private T value;
        private Node<T> previous;
        private Node<T> next;

        private Node(T value) {
            this.value = value;
        }
    }

    private Node<T> head;
    private Node<T> tail;
    private int size;

    // Counts structural changes, so that iterators can detect them.
    private int changes;

    @SafeVarargs
    public static <T> CustomLinkedList<T> of(T... values) {

        CustomLinkedList<T> list = new CustomLinkedList<>();

        for (T value : values) {
            list.addLast(value);
        }

        return list;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void addFirst(T value) {
        insertBefore(head, value);
    }

    public void addLast(T value) {
        insertBefore(null, value);
    }

    // Insert at any position. The index may be equal to the size.
    public void add(int index, T value) {

        if (index < 0 || index > size) {
            throw new IndexOutOfBoundsException("Index " + index + ", size " + size);
        }

        insertBefore(index == size ? null : nodeAt(index), value);
    }

    public T get(int index) {
        return nodeAt(index).value;
    }

    // Replace a value and return the old one.
    public T set(int index, T value) {

        Node<T> node = nodeAt(index);
        T old = node.value;
        node.value = value;
        return old;
    }

    public T removeFirst() {
        requireNotEmpty();
        return unlink(head);
    }

    public T removeLast() {
        requireNotEmpty();
        return unlink(tail);
    }

    public T removeAt(int index) {
        return unlink(nodeAt(index));
    }

    // Remove the first equal value. Returns false when it does not exist.
    public boolean remove(T value) {

        for (Node<T> node = head; node != null; node = node.next) {

            // Objects.equals also works for null values.
            if (Objects.equals(node.value, value)) {
                unlink(node);
                return true;
            }
        }

        return false;
    }

    public int indexOf(T value) {

        int index = 0;

        for (T current : this) {

            if (Objects.equals(current, value)) {
                return index;
            }

            index++;
        }

        return -1;
    }

    public void clear() {
        head = null;
        tail = null;
        size = 0;
        changes++;
    }

    // Reverse the list in place by swapping both links of every node.
    public void reverse() {

        Node<T> node = head;

        while (node != null) {
            Node<T> next = node.next;
            node.next = node.previous;
            node.previous = next;
            node = next;
        }

        Node<T> oldHead = head;
        head = tail;
        tail = oldHead;
        changes++;
    }

    // Merge sort fits linked lists well: merging only changes links,
    // it needs no extra array and no random access.
    public void sort(Comparator<? super T> comparator) {

        head = sortNodes(head, size, comparator);

        // Sorting only sets the "next" links. Repair the "previous" links here.
        Node<T> previous = null;

        for (Node<T> node = head; node != null; node = node.next) {
            node.previous = previous;
            previous = node;
        }

        tail = previous;
        changes++;
    }

    private Node<T> sortNodes(Node<T> first, int length, Comparator<? super T> comparator) {

        if (length <= 1) {
            return first;
        }

        // Walk to the end of the left half and cut the chain there.
        int half = length / 2;
        Node<T> cut = first;

        for (int i = 1; i < half; i++) {
            cut = cut.next;
        }

        Node<T> second = cut.next;
        cut.next = null;

        return merge(sortNodes(first, half, comparator),
                sortNodes(second, length - half, comparator), comparator);
    }

    private Node<T> merge(Node<T> left, Node<T> right, Comparator<? super T> comparator) {

        // A temporary first node avoids special cases for the empty result.
        Node<T> start = new Node<>(null);
        Node<T> last = start;

        while (left != null && right != null) {

            // "<=" keeps equal values in their order (a stable sort).
            if (comparator.compare(left.value, right.value) <= 0) {
                last.next = left;
                left = left.next;
            } else {
                last.next = right;
                right = right.next;
            }

            last = last.next;
        }

        last.next = left != null ? left : right;
        return start.next;
    }

    // Find a node from the closer end of the list.
    private Node<T> nodeAt(int index) {

        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index " + index + ", size " + size);
        }

        Node<T> node;

        if (index < size / 2) {
            node = head;
            for (int i = 0; i < index; i++) {
                node = node.next;
            }
        } else {
            node = tail;
            for (int i = size - 1; i > index; i--) {
                node = node.previous;
            }
        }

        return node;
    }

    // Insert a value before a node. The node null stands for "after the tail".
    private void insertBefore(Node<T> next, T value) {

        Node<T> node = new Node<>(value);
        Node<T> previous = next == null ? tail : next.previous;

        node.previous = previous;
        node.next = next;

        if (previous == null) {
            head = node;
        } else {
            previous.next = node;
        }

        if (next == null) {
            tail = node;
        } else {
            next.previous = node;
        }

        size++;
        changes++;
    }

    // Connect the neighbours with each other, so that nothing points to the node.
    private T unlink(Node<T> node) {

        if (node.previous == null) {
            head = node.next;
        } else {
            node.previous.next = node.next;
        }

        if (node.next == null) {
            tail = node.previous;
        } else {
            node.next.previous = node.previous;
        }

        size--;
        changes++;
        return node.value;
    }

    private void requireNotEmpty() {
        if (isEmpty()) {
            throw new NoSuchElementException("The list is empty.");
        }
    }

    @Override
    public Iterator<T> iterator() {
        return new ListIterator(true);
    }

    // Allows for-each loops from the last to the first value.
    public Iterable<T> backwards() {
        return () -> new ListIterator(false);
    }

    private class ListIterator implements Iterator<T> {

        private final boolean forward;
        private Node<T> next;
        private Node<T> lastReturned;
        private int expectedChanges = changes;

        private ListIterator(boolean forward) {
            this.forward = forward;
            this.next = forward ? head : tail;
        }

        @Override
        public boolean hasNext() {
            return next != null;
        }

        @Override
        public T next() {

            checkForChanges();

            if (next == null) {
                throw new NoSuchElementException("There are no more values.");
            }

            lastReturned = next;
            next = forward ? next.next : next.previous;
            return lastReturned.value;
        }

        // The only safe way to remove values during a loop.
        @Override
        public void remove() {

            checkForChanges();

            if (lastReturned == null) {
                throw new IllegalStateException("Call next() before remove().");
            }

            unlink(lastReturned);
            lastReturned = null;
            expectedChanges = changes;
        }

        // Fail fast instead of continuing with wrong data.
        private void checkForChanges() {
            if (expectedChanges != changes) {
                throw new ConcurrentModificationException("The list was changed during the loop.");
            }
        }
    }

    @Override
    public boolean equals(Object other) {

        if (!(other instanceof CustomLinkedList<?> list) || size != list.size) {
            return false;
        }

        Iterator<?> values = list.iterator();

        for (T value : this) {
            if (!Objects.equals(value, values.next())) {
                return false;
            }
        }

        return true;
    }

    @Override
    public int hashCode() {

        int hash = 1;

        for (T value : this) {
            hash = 31 * hash + Objects.hashCode(value);
        }

        return hash;
    }

    @Override
    public String toString() {

        StringJoiner text = new StringJoiner(" <-> ", "[", "]");

        for (T value : this) {
            text.add(String.valueOf(value));
        }

        return text.toString();
    }
}
