// 061-QuickSort.java
// Author: Furkan Yavuz Genç
// Description: Splits the values into smaller, equal and larger than a pivot
// and sorts the outer parts again.

package sorting;

import java.util.concurrent.ThreadLocalRandom;

public class QuickSort implements SortAlgorithm {

    private static final int SMALL_RANGE = 16;

    @Override
    public String name() {
        return "Quick Sort";
    }

    @Override
    public String complexity() {
        return "O(n log n)";
    }

    @Override
    public void sort(int[] values) {
        sort(values, 0, values.length - 1);
    }

    private void sort(int[] values, int from, int to) {

        // The loop replaces the recursion for the larger part. This keeps
        // the recursion depth small and prevents a stack overflow.
        while (to - from >= SMALL_RANGE) {

            int pivot = medianOfThree(values[random(from, to)], values[random(from, to)],
                    values[random(from, to)]);
            int smaller = from;
            int current = from;
            int larger = to;

            // Three-way partition: many equal values are handled only once.
            while (current <= larger) {
                if (values[current] < pivot) {
                    SortAlgorithm.swap(values, smaller++, current++);
                } else if (values[current] > pivot) {
                    SortAlgorithm.swap(values, current, larger--);
                } else {
                    current++;
                }
            }

            if (smaller - from < to - larger) {
                sort(values, from, smaller - 1);
                from = larger + 1;
            } else {
                sort(values, larger + 1, to);
                to = smaller - 1;
            }
        }

        InsertionSort.sortRange(values, from, to);
    }

    // Fixed positions such as the middle can be bad choices for sorted data.
    // Random positions make the slow worst case extremely unlikely.
    private int random(int from, int to) {
        return ThreadLocalRandom.current().nextInt(from, to + 1);
    }

    private int medianOfThree(int a, int b, int c) {
        return Math.max(Math.min(a, b), Math.min(Math.max(a, b), c));
    }
}
