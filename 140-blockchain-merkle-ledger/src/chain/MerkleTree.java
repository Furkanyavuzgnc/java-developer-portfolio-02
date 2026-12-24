// 140-MerkleTree.java
// Author: Furkan Yavuz Genç
// Description: Combines the hashes of all transactions to a single one.

package chain;

import java.util.ArrayList;
import java.util.List;

/*
 *              root
 *            /      \
 *         H12        H34
 *        /   \      /   \
 *      H1    H2   H3    H4
 *
 * To prove that transaction 3 is part of the block, only H4 and H12 are
 * necessary. For a million transactions the proof has only 20 hashes.
 */
public final class MerkleTree {

    // left: this hash belongs to the left side of the pair
    public record Step(String hash, boolean left) {
    }

    // levels[0] are the leaves, the last level contains only the root
    private final List<List<String>> levels = new ArrayList<>();

    public MerkleTree(List<String> hashes) {

        if (hashes.isEmpty()) {
            throw new IllegalArgumentException("A tree needs at least one leaf.");
        }

        levels.add(hashes.stream().map(MerkleTree::leaf).toList());

        while (levels.getLast().size() > 1) {

            List<String> below = levels.getLast();
            List<String> level = new ArrayList<>();

            for (int i = 0; i + 1 < below.size(); i += 2) {
                level.add(node(below.get(i), below.get(i + 1)));
            }
            // A single hash at the end goes up unchanged. Bitcoin duplicates
            // it, which made two different lists have the same root.
            if (below.size() % 2 == 1) {
                level.add(below.getLast());
            }

            levels.add(level);
        }
    }

    // Different prefixes, so that nobody can present an inner node as a leaf.
    private static String leaf(String hash) {
        return Hash.of("leaf", hash);
    }

    private static String node(String left, String right) {
        return Hash.of("node", left, right);
    }

    public String root() {
        return levels.getLast().getFirst();
    }

    public List<Step> proof(int index) {

        List<Step> steps = new ArrayList<>();
        int position = index;

        for (List<String> level : levels.subList(0, levels.size() - 1)) {
            int neighbor = position ^ 1;
            if (neighbor < level.size()) {
                steps.add(new Step(level.get(neighbor), neighbor < position));
            }
            position /= 2;
        }

        return steps;
    }

    // Needs neither the block nor the other transactions.
    public static boolean verify(String hash, List<Step> proof, String root) {
        String current = leaf(hash);
        for (Step step : proof) {
            current = step.left() ? node(step.hash(), current) : node(current, step.hash());
        }
        return current.equals(root);
    }
}
