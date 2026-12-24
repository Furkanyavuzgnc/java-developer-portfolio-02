// 079-Trie.java
// Author: Furkan Yavuz Genç
// Description: A prefix tree. Words with the same beginning share the same
// path, so all words with a prefix are found quickly.

package autocomplete;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.TreeMap;

public class Trie {

    private static class Node {

        private final Map<Character, Node> children = new TreeMap<>();

        // The original spelling. It is null when no word ends here.
        private String word;
        private int weight;

        // The largest weight in this node and everything below it.
        private int bestWeight;
    }

    // Better suggestions first: a higher weight, then the alphabetical order.
    private static final Comparator<Suggestion> BEST_FIRST =
            Comparator.comparingInt(Suggestion::weight).reversed().thenComparing(Suggestion::word);

    private final Node root = new Node();
    private int size;

    public int size() {
        return size;
    }

    // Add a word or increase its weight.
    public void add(String word, int weight) {

        if (word.isBlank() || weight < 1) {
            throw new IllegalArgumentException("A word and a positive weight are required.");
        }

        List<Node> path = new ArrayList<>();
        Node node = root;
        path.add(root);

        for (char letter : normalize(word).toCharArray()) {
            node = node.children.computeIfAbsent(letter, _ -> new Node());
            path.add(node);
        }

        if (node.word == null) {
            node.word = word;
            size++;
        }

        node.weight += weight;

        // Tell all nodes above about the new weight.
        for (Node parent : path) {
            parent.bestWeight = Math.max(parent.bestWeight, node.weight);
        }
    }

    public boolean contains(String word) {
        Node node = findNode(word);
        return node != null && node.word != null;
    }

    // Remove a word and all branches that are not needed anymore.
    public boolean remove(String word) {

        if (!contains(word)) {
            return false;
        }

        remove(root, normalize(word), 0);
        size--;
        return true;
    }

    private void remove(Node node, String key, int depth) {

        if (depth == key.length()) {
            node.word = null;
            node.weight = 0;
        } else {
            Node child = node.children.get(key.charAt(depth));
            remove(child, key, depth + 1);

            if (child.word == null && child.children.isEmpty()) {
                node.children.remove(key.charAt(depth));
            }
        }

        node.bestWeight = node.children.values().stream()
                .mapToInt(child -> child.bestWeight)
                .reduce(node.weight, Math::max);
    }

    // Return the best words that start with the prefix. The queue always opens
    // the most promising branch first, so most of the tree is never visited.
    public List<Suggestion> suggest(String prefix, int limit) {

        List<Suggestion> result = new ArrayList<>();
        Node start = findNode(prefix);

        if (start == null || limit < 1) {
            return result;
        }

        // An element is either a branch (node) or a finished suggestion.
        record Candidate(int weight, Node node, Suggestion suggestion) {
        }

        PriorityQueue<Candidate> queue = new PriorityQueue<>(
                Comparator.comparingInt(Candidate::weight).reversed()
                        // Open branches before finished words with the same weight,
                        // so that the alphabetical order is correct.
                        .thenComparing(candidate -> candidate.suggestion() != null)
                        .thenComparing(Candidate::suggestion, Comparator.nullsFirst(BEST_FIRST)));

        queue.add(new Candidate(start.bestWeight, start, null));

        while (!queue.isEmpty() && result.size() < limit) {

            Candidate candidate = queue.poll();

            if (candidate.suggestion() != null) {
                result.add(candidate.suggestion());
                continue;
            }

            Node node = candidate.node();

            if (node.word != null) {
                queue.add(new Candidate(node.weight, null, new Suggestion(node.word, node.weight)));
            }

            for (Node child : node.children.values()) {
                queue.add(new Candidate(child.bestWeight, child, null));
            }
        }

        return result;
    }

    private Node findNode(String prefix) {

        Node node = root;

        for (char letter : normalize(prefix).toCharArray()) {

            node = node.children.get(letter);

            if (node == null) {
                return null;
            }
        }

        return node;
    }

    private static String normalize(String text) {
        return text.toLowerCase(Locale.ROOT);
    }
}
