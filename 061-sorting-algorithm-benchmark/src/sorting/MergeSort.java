// 061-MergeSort.java
// Author: Furkan Yavuz Genç
// Description: Sorts both halves separately and merges them with the help of
// a second array.

package sorting;

public class MergeSort implements SortAlgorithm {

    @Override
    public String name() {
        return "Merge Sort";
    }

    @Override
    public String complexity() {
        return "O(n log n)";
    }

    @Override
    public void sort(int[] values) {
        // One shared helper array is faster than a new one for each merge.
        sort(values, new int[values.length], 0, values.length - 1);
    }

    private void sort(int[] values, int[] helper, int from, int to) {

        if (from >= to) {
            return;
        }

        int middle = (from + to) >>> 1;
        sort(values, helper, from, middle);
        sort(values, helper, middle + 1, to);

        // The halves are already in order, so there is nothing to merge.
        if (values[middle] <= values[middle + 1]) {
            return;
        }

        merge(values, helper, from, middle, to);
    }

    private void merge(int[] values, int[] helper, int from, int middle, int to) {

        System.arraycopy(values, from, helper, from, to - from + 1);

        int left = from;
        int right = middle + 1;

        for (int target = from; target <= to; target++) {

            // Take from the left if the right is empty or the left is smaller.
            if (right > to || left <= middle && helper[left] <= helper[right]) {
                values[target] = helper[left++];
            } else {
                values[target] = helper[right++];
            }
        }
    }
}
