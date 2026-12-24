// 134-ExactCover.java
// Author: Furkan Yavuz Genç
// Description: Solves exact cover problems with Algorithm X and dancing
// links by Donald Knuth.

package cover;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

/*
 * The problem: a table with zeros and ones is given. Choose some rows, so that
 * every column contains exactly one 1.
 *
 *          A B C D
 *   row 1  1 0 0 1
 *   row 2  0 1 1 0      Solution: rows 1 and 2
 *   row 3  0 1 0 1
 *
 * Every 1 is a node that is linked to its neighbours in all four directions.
 * Removing a node from a list needs two steps:
 *
 *   right[left[x]] = right[x];   left[right[x]] = left[x];
 *
 * The node x itself still knows its neighbours. Therefore two steps are also
 * enough to put it back, and going back after a wrong choice costs almost
 * nothing. The links "dance".
 */
public final class ExactCover {

    // choices: how often the search had to choose between several rows
    // complete: false if the search was stopped by the limit of steps
    public record Result(int solutions, long steps, long choices, boolean complete) {
    }

    // Arrays instead of objects: less memory and faster. Node 0 is the start of
    // the list of columns, the nodes 1 to n are the columns.
    private int[] left;
    private int[] right;
    private int[] up;
    private int[] down;
    private int[] column;
    private int[] rowOf;
    private final int[] sizes;
    private int nodes;

    private final List<Integer> chosen = new ArrayList<>();
    private Predicate<List<Integer>> listener;
    private long maxSteps;
    private long steps;
    private long choices;
    private int solutions;
    private boolean stopped;
    private boolean complete;

    // Optional columns may stay empty, but cannot be used twice.
    public ExactCover(int requiredColumns, int optionalColumns) {

        int columns = requiredColumns + optionalColumns;
        int capacity = 4 * (columns + 1);
        left = new int[capacity];
        right = new int[capacity];
        up = new int[capacity];
        down = new int[capacity];
        column = new int[capacity];
        rowOf = new int[capacity];
        sizes = new int[columns + 1];
        nodes = columns + 1;

        for (int i = 0; i <= columns; i++) {
            up[i] = i;
            down[i] = i;
            column[i] = i;
            // Optional columns are not in the list, so they are never chosen.
            boolean linked = i <= requiredColumns;
            left[i] = linked ? i - 1 : i;
            right[i] = linked ? i + 1 : i;
        }

        left[0] = requiredColumns;
        right[requiredColumns] = 0;
    }

    // Columns are counted from 0.
    public void addRow(int row, int... columns) {

        int first = nodes;

        for (int index : columns) {

            int header = index + 1;
            int node = nodes++;
            ensureCapacity();

            rowOf[node] = row;
            column[node] = header;
            up[node] = up[header];
            down[node] = header;
            down[up[header]] = node;
            up[header] = node;
            sizes[header]++;

            left[node] = node == first ? node : node - 1;
            right[node] = first;
            right[left[node]] = node;
            left[first] = node;
        }
    }

    private void ensureCapacity() {
        if (nodes >= left.length) {
            int size = left.length * 2;
            left = Arrays.copyOf(left, size);
            right = Arrays.copyOf(right, size);
            up = Arrays.copyOf(up, size);
            down = Arrays.copyOf(down, size);
            column = Arrays.copyOf(column, size);
            rowOf = Arrays.copyOf(rowOf, size);
        }
    }

    // The listener gets the rows of every solution and returns false to stop.
    // Afterwards, all links are restored, so the search can be repeated.
    public Result solve(long stepLimit, Predicate<List<Integer>> solutionListener) {
        listener = solutionListener;
        maxSteps = stepLimit;
        steps = 0;
        choices = 0;
        solutions = 0;
        stopped = false;
        complete = true;
        search();
        return new Result(solutions, steps, choices, complete);
    }

    private void search() {

        if (right[0] == 0) {
            solutions++;
            stopped = !listener.test(List.copyOf(chosen));
            return;
        }
        if (++steps > maxSteps) {
            stopped = true;
            complete = false;
            return;
        }

        int header = smallestColumn();

        if (sizes[header] == 0) {
            return;
        }
        if (sizes[header] > 1) {
            choices++;
        }

        cover(header);

        for (int row = down[header]; row != header && !stopped; row = down[row]) {

            chosen.add(rowOf[row]);
            for (int node = right[row]; node != row; node = right[node]) {
                cover(column[node]);
            }

            search();

            // Exactly the reverse order. Otherwise the links would be wrong.
            for (int node = left[row]; node != row; node = left[node]) {
                uncover(column[node]);
            }
            chosen.removeLast();
        }

        uncover(header);
    }

    // The column with the fewest possibilities keeps the search tree small.
    private int smallestColumn() {
        int best = right[0];
        for (int header = right[0]; header != 0; header = right[header]) {
            if (sizes[header] < sizes[best]) {
                best = header;
            }
            if (sizes[best] <= 1) {
                break;
            }
        }
        return best;
    }

    // Removes a column and all rows that have a 1 in it.
    private void cover(int header) {
        right[left[header]] = right[header];
        left[right[header]] = left[header];
        for (int row = down[header]; row != header; row = down[row]) {
            for (int node = right[row]; node != row; node = right[node]) {
                down[up[node]] = down[node];
                up[down[node]] = up[node];
                sizes[column[node]]--;
            }
        }
    }

    private void uncover(int header) {
        for (int row = up[header]; row != header; row = up[row]) {
            for (int node = left[row]; node != row; node = left[node]) {
                sizes[column[node]]++;
                down[up[node]] = node;
                up[down[node]] = node;
            }
        }
        right[left[header]] = header;
        left[right[header]] = header;
    }
}
