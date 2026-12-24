// 114-MyersDiff.java
// Author: Furkan Yavuz Genç
// Description: Finds the smallest number of insertions and deletions with
// the algorithm of Eugene W. Myers.

package diff;

import diff.Edit.Kind;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/*
 * Imagine a grid with the old list at the top and the new list on the left:
 *
 *   - a step to the right deletes an old element
 *   - a step down inserts a new element
 *   - a diagonal step keeps an equal element and is free
 *
 * We look for the way to the lower right corner with the fewest paid steps. For
 * each number of steps d, only the farthest point on every diagonal
 * k = x - y has to be remembered.
 */
public final class MyersDiff {

    private MyersDiff() {
    }

    public static <T> List<Edit> compare(List<T> oldItems, List<T> newItems) {

        // Equal parts at the beginning and at the end are very common.
        int start = 0;
        int oldEnd = oldItems.size();
        int newEnd = newItems.size();

        while (start < oldEnd && start < newEnd && oldItems.get(start).equals(newItems.get(start))) {
            start++;
        }
        while (oldEnd > start && newEnd > start && oldItems.get(oldEnd - 1).equals(newItems.get(newEnd - 1))) {
            oldEnd--;
            newEnd--;
        }

        List<Edit> edits = new ArrayList<>();

        for (int i = 0; i < start; i++) {
            edits.add(new Edit(Kind.KEEP, i, i));
        }

        edits.addAll(search(oldItems.subList(start, oldEnd), newItems.subList(start, newEnd), start));

        for (int i = 0; oldEnd + i < oldItems.size(); i++) {
            edits.add(new Edit(Kind.KEEP, oldEnd + i, newEnd + i));
        }

        return edits;
    }

    private static <T> List<Edit> search(List<T> a, List<T> b, int shift) {

        int max = a.size() + b.size();
        int offset = max + 1;
        int[] farthest = new int[2 * max + 3];

        // The state before each round is needed to find the way back.
        List<int[]> history = new ArrayList<>();

        for (int d = 0; d <= max; d++) {

            // Only the diagonals -d to d were reached, so only they are copied.
            history.add(Arrays.copyOfRange(farthest, offset - d, offset + d + 1));

            for (int k = -d; k <= d; k += 2) {

                int x = goesDown(farthest, offset, k, d) ? farthest[offset + k + 1] : farthest[offset + k - 1] + 1;
                int y = x - k;

                while (x < a.size() && y < b.size() && a.get(x).equals(b.get(y))) {
                    x++;
                    y++;
                }

                farthest[offset + k] = x;

                if (x >= a.size() && y >= b.size()) {
                    return walkBack(history, a.size(), b.size(), shift);
                }
            }
        }

        throw new IllegalStateException("This cannot happen.");
    }

    // Come from the diagonal above (insert) or from the left (delete)?
    private static boolean goesDown(int[] farthest, int offset, int k, int d) {
        return k == -d || k != d && farthest[offset + k - 1] < farthest[offset + k + 1];
    }

    private static List<Edit> walkBack(List<int[]> history, int x, int y, int shift) {

        List<Edit> edits = new ArrayList<>();

        for (int d = history.size() - 1; d > 0; d--) {

            // The saved part starts at diagonal -d, so d is its middle.
            int[] farthest = history.get(d);
            int k = x - y;
            int previousK = goesDown(farthest, d, k, d) ? k + 1 : k - 1;
            int previousX = farthest[d + previousK];
            int previousY = previousX - previousK;

            while (x > previousX && y > previousY) {
                x--;
                y--;
                edits.add(new Edit(Kind.KEEP, x + shift, y + shift));
            }

            edits.add(new Edit(previousK == k + 1 ? Kind.INSERT : Kind.DELETE, previousX + shift, previousY + shift));
            x = previousX;
            y = previousY;
        }

        while (x > 0) {
            x--;
            y--;
            edits.add(new Edit(Kind.KEEP, x + shift, y + shift));
        }

        return edits.reversed();
    }
}
