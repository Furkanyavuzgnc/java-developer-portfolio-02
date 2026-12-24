// 061-SelectionSort.java
// Author: Furkan Yavuz Genç
// Description: Selects the smallest remaining value and puts it at the next
// position.

package sorting;

public class SelectionSort implements SortAlgorithm {

    @Override
    public String name() {
        return "Selection Sort";
    }

    @Override
    public String complexity() {
        return "O(n^2)";
    }

    @Override
    public void sort(int[] values) {

        for (int start = 0; start < values.length - 1; start++) {

            int smallest = start;

            for (int i = start + 1; i < values.length; i++) {
                if (values[i] < values[smallest]) {
                    smallest = i;
                }
            }

            SortAlgorithm.swap(values, start, smallest);
        }
    }
}
