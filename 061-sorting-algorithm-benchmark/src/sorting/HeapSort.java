// 061-HeapSort.java
// Author: Furkan Yavuz Genç
// Description: Builds a heap, so that the largest value is always first, and
// moves it to the end again and again.

package sorting;

public class HeapSort implements SortAlgorithm {

    @Override
    public String name() {
        return "Heap Sort";
    }

    @Override
    public String complexity() {
        return "O(n log n)";
    }

    @Override
    public void sort(int[] values) {

        for (int parent = values.length / 2 - 1; parent >= 0; parent--) {
            sink(values, parent, values.length);
        }

        for (int end = values.length - 1; end > 0; end--) {
            SortAlgorithm.swap(values, 0, end);
            sink(values, 0, end);
        }
    }

    // Move a value down until both children are smaller.
    private void sink(int[] values, int parent, int size) {

        while (2 * parent + 1 < size) {

            int child = 2 * parent + 1;

            if (child + 1 < size && values[child + 1] > values[child]) {
                child++;
            }

            if (values[parent] >= values[child]) {
                return;
            }

            SortAlgorithm.swap(values, parent, child);
            parent = child;
        }
    }
}
