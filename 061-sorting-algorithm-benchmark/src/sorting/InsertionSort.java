// 061-InsertionSort.java
// Author: Furkan Yavuz Genç
// Description: Inserts every value into the sorted part on its left, like
// sorting playing cards in the hand.

package sorting;

public class InsertionSort implements SortAlgorithm {

    @Override
    public String name() {
        return "Insertion Sort";
    }

    @Override
    public String complexity() {
        return "O(n^2)";
    }

    @Override
    public void sort(int[] values) {
        sortRange(values, 0, values.length - 1);
    }

    // Quick sort also uses this method for very small ranges.
    static void sortRange(int[] values, int from, int to) {

        for (int i = from + 1; i <= to; i++) {

            int current = values[i];
            int position = i;

            // Shift larger values one place to the right.
            while (position > from && values[position - 1] > current) {
                values[position] = values[position - 1];
                position--;
            }

            values[position] = current;
        }
    }
}
