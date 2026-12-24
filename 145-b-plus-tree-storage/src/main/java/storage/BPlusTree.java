// 145-BPlusTree.java
// Author: Furkan Yavuz Genç
// Description: A search tree with many keys per node, made for data that
// does not fit into the memory.

package storage;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;

/*
 * The time for reading from a disk depends on the number of pages. A node with
 * 100 keys needs only 3 levels for a million entries, a binary tree needs 20.
 *
 * All values are in the leaves, and the leaves are connected. So a range of
 * keys can be read without going up again.
 */
final class BPlusTree {

    // With these limits, at least 3 entries fit into one page.
    static final int MAX_KEY = 255;
    static final int MAX_VALUE = 1_000;

    // A smaller node is combined with its neighbor.
    private static final int MINIMUM = Pager.USABLE / 4;

    // The result of dividing a node: the parent gets a new key and child.
    private record Split(byte[] key, int right) {
    }

    @FunctionalInterface
    interface Visitor {
        // Returns false to stop.
        boolean visit(byte[] key, byte[] value);
    }

    private final Pager pager;

    BPlusTree(Pager pager) {
        this.pager = pager;
    }

    private Node load(int id) throws IOException {
        return Node.decode(id, pager.read(id));
    }

    private void save(Node node) {
        pager.write(node.id, node.encode());
    }

    // ----- Reading -----

    private Node findLeaf(byte[] key) throws IOException {
        Node node = load(pager.root());
        while (!node.leaf) {
            node = load(node.children.get(node.childIndex(key)));
        }
        return node;
    }

    // Returns null if the key does not exist.
    byte[] get(byte[] key) throws IOException {
        if (pager.root() == 0) {
            return null;
        }
        Node leaf = findLeaf(key);
        int index = leaf.find(key);
        return index < 0 ? null : leaf.values.get(index);
    }

    // Visits all entries in order, beginning with the first key >= from.
    void visit(byte[] from, Visitor visitor) throws IOException {

        if (pager.root() == 0) {
            return;
        }

        Node leaf = findLeaf(from);
        int found = leaf.find(from);
        int index = found >= 0 ? found : -found - 1;

        while (true) {
            for (; index < leaf.keys.size(); index++) {
                if (!visitor.visit(leaf.keys.get(index), leaf.values.get(index))) {
                    return;
                }
            }
            if (leaf.next == 0) {
                return;
            }
            leaf = load(leaf.next);
            index = 0;
        }
    }

    int height() throws IOException {
        int height = 0;
        for (int id = pager.root(); id != 0; height++) {
            Node node = load(id);
            id = node.leaf ? 0 : node.children.getFirst();
        }
        return height;
    }

    // ----- Inserting -----

    // Returns the previous value or null.
    byte[] put(byte[] key, byte[] value) throws IOException {

        if (pager.root() == 0) {
            Node root = new Node(pager.allocate(), true);
            save(root);
            pager.setRoot(root.id);
        }

        byte[][] previous = new byte[1][];
        Split split = put(load(pager.root()), key, value, previous);

        if (split != null) {
            // Only here does the tree grow, so all leaves have the same depth.
            Node root = new Node(pager.allocate(), false);
            root.children.add(pager.root());
            root.keys.add(split.key);
            root.children.add(split.right);
            save(root);
            pager.setRoot(root.id);
        }

        if (previous[0] == null) {
            pager.setEntries(pager.entries() + 1);
        }

        return previous[0];
    }

    private Split put(Node node, byte[] key, byte[] value, byte[][] previous) throws IOException {

        if (node.leaf) {
            int index = node.find(key);
            if (index >= 0) {
                previous[0] = node.values.set(index, value);
            } else {
                node.keys.add(-index - 1, key);
                node.values.add(-index - 1, value);
            }
        } else {
            int index = node.childIndex(key);
            Split split = put(load(node.children.get(index)), key, value, previous);
            if (split == null) {
                return null;
            }
            node.keys.add(index, split.key);
            node.children.add(index + 1, split.right);
        }

        Split split = node.fits() ? null : split(node, new Node(pager.allocate(), node.leaf));
        save(node);
        return split;
    }

    // Moves about half of the bytes to the (empty) right node. The left node is
    // not saved here.
    private Split split(Node left, Node right) {

        int half = left.size() / 2;
        int size = 0;
        int index = 0;

        // At least one key must stay on each side.
        while (index < left.keys.size() - 1 && (index == 0 || size + left.entrySize(index) <= half)) {
            size += left.entrySize(index++);
        }

        byte[] middle = left.keys.get(index);

        if (left.leaf) {
            // The parent only gets a copy, the entry stays in the leaf.
            move(left.keys, index, right.keys);
            move(left.values, index, right.values);
            right.next = left.next;
            left.next = right.id;
        } else {
            // The middle key goes up.
            move(left.keys, index + 1, right.keys);
            left.keys.removeLast();
            move(left.children, index + 1, right.children);
        }

        save(right);
        return new Split(middle, right.id);
    }

    private static <T> void move(List<T> from, int start, List<T> to) {
        List<T> part = from.subList(start, from.size());
        to.addAll(part);
        part.clear();
    }

    // ----- Removing -----

    // Returns the removed value or null.
    byte[] remove(byte[] key) throws IOException {

        if (pager.root() == 0) {
            return null;
        }

        Node root = load(pager.root());
        byte[] removed = remove(root, key);

        if (removed != null) {
            pager.setEntries(pager.entries() - 1);
            if (root.keys.isEmpty()) {
                // Only here does the tree become lower.
                pager.setRoot(root.leaf ? 0 : root.children.getFirst());
                pager.free(root.id);
            }
        }

        return removed;
    }

    private byte[] remove(Node node, byte[] key) throws IOException {

        if (node.leaf) {
            int index = node.find(key);
            if (index < 0) {
                return null;
            }
            node.keys.remove(index);
            byte[] value = node.values.remove(index);
            save(node);
            return value;
        }

        int index = node.childIndex(key);
        Node child = load(node.children.get(index));
        byte[] removed = remove(child, key);

        if (removed != null && child.size() < MINIMUM && !node.keys.isEmpty()) {
            if (index > 0) {
                combine(node, index - 1, load(node.children.get(index - 1)), child);
            } else {
                combine(node, 0, child, load(node.children.get(1)));
            }
        }

        return removed;
    }

    // separator: the position of the key between both nodes
    private void combine(Node parent, int separator, Node left, Node right) throws IOException {

        int oldKeys = left.keys.size();
        byte[] oldKey = parent.keys.get(separator);

        if (!left.leaf) {
            left.keys.add(oldKey);
        }
        left.keys.addAll(right.keys);
        left.values.addAll(right.values);
        left.children.addAll(right.children);
        left.next = right.next;

        if (left.fits()) {
            parent.keys.remove(separator);
            parent.children.remove(separator + 1);
            save(left);
            save(parent);
            pager.free(right.id);
            return;
        }

        // Too much for one page, so both nodes get about half of it.
        Node newRight = new Node(right.id, right.leaf);
        Split split = split(left, newRight);
        parent.keys.set(separator, split.key);

        if (parent.fits()) {
            save(left);
            save(parent);
        } else {
            // Rare: the new key is longer and the parent is full. A small node
            // is not a mistake, so everything stays as it was.
            parent.keys.set(separator, oldKey);
            save(right);
        }
    }

    // ----- Checking -----

    // Used by the tests: throws an exception if a rule of the tree is broken.
    void check() throws IOException {

        boolean[] used = new boolean[pager.pageCount()];
        used[0] = true;
        int[] leaves = {0, 0};
        long entries = pager.root() == 0 ? 0 : check(pager.root(), null, null, height(), used, leaves);

        for (int id = pager.firstFree(); id != 0; id = ByteBuffer.wrap(pager.read(id)).getInt()) {
            require(!used[id], "The free page " + id + " is used.");
            used[id] = true;
        }

        for (int id = 0; id < used.length; id++) {
            require(used[id], "The page " + id + " is lost.");
        }

        require(leaves[1] == 0, "The last leaf has a next leaf.");
        require(entries == pager.entries(), "The number of entries is wrong.");
    }

    // leaves: the last visited leaf and its "next"
    private long check(int id, byte[] from, byte[] to, int height, boolean[] used, int[] leaves) throws IOException {

        require(!used[id], "The page " + id + " is used twice.");
        used[id] = true;
        Node node = load(id);
        require(node.leaf == (height == 1), "The leaves have different depths.");
        require(!node.keys.isEmpty(), "The page " + id + " is empty.");

        for (int i = 0; i < node.keys.size(); i++) {
            byte[] key = node.keys.get(i);
            require(i == 0 || Arrays.compareUnsigned(node.keys.get(i - 1), key) < 0, "The order is wrong.");
            require(from == null || Arrays.compareUnsigned(from, key) <= 0, "A key is too small.");
            require(to == null || Arrays.compareUnsigned(key, to) < 0, "A key is too large.");
        }

        if (node.leaf) {
            require(leaves[0] == 0 || leaves[1] == id, "The leaves are not connected.");
            leaves[0] = id;
            leaves[1] = node.next;
            return node.keys.size();
        }

        long entries = 0;
        for (int i = 0; i < node.children.size(); i++) {
            entries += check(node.children.get(i), i == 0 ? from : node.keys.get(i - 1),
                    i == node.keys.size() ? to : node.keys.get(i), height - 1, used, leaves);
        }
        return entries;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
