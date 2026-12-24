// 107-BkTree.java
// Author: Furkan Yavuz Genç
// Description: A tree of words that finds all words within a distance
// without comparing every word.

package spelling;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BkTree {

    // The key of a child is its distance to this word.
    private static final class Node {

        private final String word;
        private final Map<Integer, Node> children = new HashMap<>();

        private Node(String word) {
            this.word = word;
        }
    }

    // The result of a search. "compared" shows how much work was saved.
    public record Result(List<String> words, int compared) {
    }

    private Node root;
    private int size;

    // Returns false if the word already exists.
    public boolean add(String word) {

        if (root == null) {
            root = new Node(word);
            size = 1;
            return true;
        }

        Node node = root;

        while (true) {

            int distance = EditDistance.levenshtein(word, node.word);

            if (distance == 0) {
                return false;
            }

            Node child = node.children.get(distance);

            if (child == null) {
                node.children.put(distance, new Node(word));
                size++;
                return true;
            }

            node = child;
        }
    }

    /*
     * If the searched word has distance d to a node, then every word within the
     * limit has a distance between d - limit and d + limit to this node. This
     * follows from the triangle inequality. All other children are skipped.
     */
    public Result search(String word, int limit) {

        List<String> found = new ArrayList<>();
        Deque<Node> open = new ArrayDeque<>();
        int compared = 0;

        if (root != null) {
            open.push(root);
        }

        while (!open.isEmpty()) {

            Node node = open.pop();
            int distance = EditDistance.levenshtein(word, node.word);
            compared++;

            if (distance <= limit) {
                found.add(node.word);
            }

            for (int next = Math.max(1, distance - limit); next <= distance + limit; next++) {
                Node child = node.children.get(next);
                if (child != null) {
                    open.push(child);
                }
            }
        }

        return new Result(found, compared);
    }

    public int size() {
        return size;
    }
}
