// 103-AvlTree.java
// Author: Furkan Yavuz Genç
// Description: A self-balancing search tree. Every change records its steps,
// so they can be shown one after another.

package avl;

import java.util.ArrayList;
import java.util.List;

public class AvlTree {

    // Nodes are immutable. Every step can therefore keep a complete picture of
    // the tree without copying it: unchanged parts are shared.
    public record Node(int key, Node left, Node right, int height) {

        static Node of(int key, Node left, Node right) {
            return new Node(key, left, right, 1 + Math.max(heightOf(left), heightOf(right)));
        }

        // Positive: the left side is higher. Allowed are -1, 0 and 1.
        public int balance() {
            return heightOf(left) - heightOf(right);
        }
    }

    // One picture of the animation.
    public record Step(Node root, int highlighted, String description) {
    }

    private Node root;
    private int size;
    private List<Step> steps = new ArrayList<>();

    public static int heightOf(Node node) {
        return node == null ? 0 : node.height();
    }

    public Node root() {
        return root;
    }

    public int size() {
        return size;
    }

    // Returns the steps of the insertion. The key is ignored if it exists.
    public List<Step> insert(int key) {

        steps = new ArrayList<>();

        if (contains(key)) {
            steps.add(new Step(root, key, key + " is already in the tree."));
            return steps;
        }

        // First insert like in a normal search tree, without balancing.
        List<Integer> path = pathTo(key);
        root = insertPlain(root, key);
        size++;
        steps.add(new Step(root, key, "Insert " + key + " as a leaf."));

        rebalance(path);
        return steps;
    }

    public List<Step> remove(int key) {

        steps = new ArrayList<>();

        if (!contains(key)) {
            steps.add(new Step(root, key, key + " is not in the tree."));
            return steps;
        }

        steps.add(new Step(root, key, "Remove " + key + "."));
        Node node = find(key);
        List<Integer> path = pathTo(key);

        if (node.left() != null && node.right() != null) {

            // The next larger key takes the place of the removed one.
            int successor = smallest(node.right());
            path = pathTo(successor);
            path.replaceAll(item -> item == key ? successor : item);
            steps.add(new Step(root, successor, key + " has two children. " + successor
                    + " is the next larger key and takes its place."));
        }

        root = removePlain(root, key);
        size--;
        rebalance(path);
        steps.add(new Step(root, Integer.MIN_VALUE, "Finished. The tree is balanced."));
        return steps;
    }

    // Check all nodes on the way from the change up to the root.
    private void rebalance(List<Integer> path) {

        for (int key : path.reversed()) {

            Node node = find(key);

            if (node == null || Math.abs(node.balance()) <= 1) {
                continue;
            }

            steps.add(new Step(root, key, key + " is out of balance (" + node.balance() + ")."));

            if (node.balance() > 1) {
                // Left-right case: the inner grandchild is higher.
                if (node.left().balance() < 0) {
                    rotate(node.left().key(), true);
                }
                rotate(key, false);
            } else {
                if (node.right().balance() > 0) {
                    rotate(node.right().key(), false);
                }
                rotate(key, true);
            }
        }
    }

    private void rotate(int key, boolean left) {
        root = replace(root, key, left);
        steps.add(new Step(root, key, "Rotate " + (left ? "left" : "right") + " at " + key + "."));
    }

    // Walk down to the key and rotate there. The nodes above are rebuilt.
    private static Node replace(Node node, int key, boolean left) {

        if (key < node.key()) {
            return Node.of(node.key(), replace(node.left(), key, left), node.right());
        }
        if (key > node.key()) {
            return Node.of(node.key(), node.left(), replace(node.right(), key, left));
        }

        return left ? rotateLeft(node) : rotateRight(node);
    }

    /*
     *     node              child
     *    /    \            /     \
     *   a    child   ->  node     c
     *        /   \      /    \
     *       b     c    a      b
     */
    private static Node rotateLeft(Node node) {
        Node child = node.right();
        return Node.of(child.key(), Node.of(node.key(), node.left(), child.left()), child.right());
    }

    private static Node rotateRight(Node node) {
        Node child = node.left();
        return Node.of(child.key(), child.left(), Node.of(node.key(), child.right(), node.right()));
    }

    private static Node insertPlain(Node node, int key) {

        if (node == null) {
            return Node.of(key, null, null);
        }

        return key < node.key()
                ? Node.of(node.key(), insertPlain(node.left(), key), node.right())
                : Node.of(node.key(), node.left(), insertPlain(node.right(), key));
    }

    private static Node removePlain(Node node, int key) {

        if (key < node.key()) {
            return Node.of(node.key(), removePlain(node.left(), key), node.right());
        }
        if (key > node.key()) {
            return Node.of(node.key(), node.left(), removePlain(node.right(), key));
        }
        if (node.left() == null) {
            return node.right();
        }
        if (node.right() == null) {
            return node.left();
        }

        int successor = smallest(node.right());
        return Node.of(successor, node.left(), removePlain(node.right(), successor));
    }

    private static int smallest(Node node) {
        return node.left() == null ? node.key() : smallest(node.left());
    }

    private Node find(int key) {

        Node node = root;

        while (node != null && node.key() != key) {
            node = key < node.key() ? node.left() : node.right();
        }

        return node;
    }

    public boolean contains(int key) {
        return find(key) != null;
    }

    // The keys from the root down to the key or to its future parent.
    private List<Integer> pathTo(int key) {

        List<Integer> path = new ArrayList<>();
        Node node = root;

        while (node != null) {
            path.add(node.key());
            node = key == node.key() ? null : key < node.key() ? node.left() : node.right();
        }

        return path;
    }

    // All keys in ascending order.
    public List<Integer> keys() {
        List<Integer> keys = new ArrayList<>();
        collect(root, keys);
        return keys;
    }

    private static void collect(Node node, List<Integer> keys) {
        if (node != null) {
            collect(node.left(), keys);
            keys.add(node.key());
            collect(node.right(), keys);
        }
    }

    public void clear() {
        root = null;
        size = 0;
    }
}
