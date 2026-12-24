// 061-ShellSort.java
// Author: Furkan Yavuz Genç
// Description: An insertion sort that first compares values far apart, so
// that they move over long distances quickly.

package sorting;

public class ShellSort implements SortAlgorithm {

    @Override
    public String name() {
        return "Shell Sort";
    }

    @Override
    public String complexity() {
        return "O(n^1.5)";
    }

    @Override
    public void sort(int[] values) {

        // Knuth's gaps: 1, 4, 13, 40, 121 ...
        int gap = 1;

        while (gap < values.length / 3) {
            gap = 3 * gap + 1;
        }

        for (; gap > 0; gap /= 3) {

            for (int i = gap; i < values.length; i++) {

                int current = values[i];
                int position = i;

                while (position >= gap && values[position - gap] > current) {
                    values[position] = values[position - gap];
                    position -= gap;
                }

                values[position] = current;
            }
        }
    }
}
