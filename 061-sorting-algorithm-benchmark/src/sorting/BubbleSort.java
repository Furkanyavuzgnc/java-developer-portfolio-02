// 061-BubbleSort.java
// Author: Furkan Yavuz Genç
// Description: Swaps neighbours until nothing changes. Large values move to
// the end like bubbles.

package sorting;

public class BubbleSort implements SortAlgorithm {

    @Override
    public String name() {
        return "Bubble Sort";
    }

    @Override
    public String complexity() {
        return "O(n^2)";
    }

    @Override
    public void sort(int[] values) {

        int end = values.length - 1;

        while (end > 0) {

            // Everything behind the last swap is already in order.
            int lastSwap = 0;

            for (int i = 0; i < end; i++) {
                if (values[i] > values[i + 1]) {
                    SortAlgorithm.swap(values, i, i + 1);
                    lastSwap = i;
                }
            }

            end = lastSwap;
        }
    }
}
