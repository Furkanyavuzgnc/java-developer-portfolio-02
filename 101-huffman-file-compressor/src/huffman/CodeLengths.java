// 101-CodeLengths.java
// Author: Furkan Yavuz Genç
// Description: Builds the Huffman tree and returns only the length of the
// code for each byte.

package huffman;

import java.util.Comparator;
import java.util.PriorityQueue;

final class CodeLengths {

    // The order number makes the result independent of the queue implementation.
    private sealed interface Node {
        long weight();

        int order();
    }

    private record Leaf(int symbol, long weight, int order) implements Node {
    }

    private record Branch(Node left, Node right, long weight, int order) implements Node {
    }

    private CodeLengths() {
    }

    // Join the two rarest nodes again and again. Rare bytes end up deep in the
    // tree and get long codes, frequent bytes stay close to the root.
    static int[] fromFrequencies(long[] frequencies) {

        PriorityQueue<Node> queue = new PriorityQueue<>(
                Comparator.comparingLong(Node::weight).thenComparingInt(Node::order));
        int order = 0;

        for (int symbol = 0; symbol < frequencies.length; symbol++) {
            if (frequencies[symbol] > 0) {
                queue.add(new Leaf(symbol, frequencies[symbol], order++));
            }
        }

        int[] lengths = new int[frequencies.length];

        if (queue.isEmpty()) {
            return lengths;
        }

        // A file with only one kind of byte still needs one bit per byte.
        if (queue.size() == 1 && queue.peek() instanceof Leaf(int symbol, _, _)) {
            lengths[symbol] = 1;
            return lengths;
        }

        while (queue.size() > 1) {
            Node left = queue.remove();
            Node right = queue.remove();
            queue.add(new Branch(left, right, left.weight() + right.weight(), order++));
        }

        collect(queue.remove(), 0, lengths);
        return lengths;
    }

    private static void collect(Node node, int depth, int[] lengths) {
        switch (node) {
            case Leaf(int symbol, _, _) -> lengths[symbol] = depth;
            case Branch(Node left, Node right, _, _) -> {
                collect(left, depth + 1, lengths);
                collect(right, depth + 1, lengths);
            }
        }
    }
}
