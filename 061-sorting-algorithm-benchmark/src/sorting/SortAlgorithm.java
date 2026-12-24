// 061-SortAlgorithm.java
// Author: Furkan Yavuz Genç
// Description: The common interface of all sorting algorithms.

package sorting;

public interface SortAlgorithm {

    String name();

    // The usual running time, for the result table.
    String complexity();

    // Sort the array in place from the smallest to the largest value.
    void sort(int[] values);

    // Slow algorithms are skipped for large arrays.
    default boolean isQuadratic() {
        return complexity().equals("O(n^2)");
    }

    static void swap(int[] values, int first, int second) {
        int temporary = values[first];
        values[first] = values[second];
        values[second] = temporary;
    }
}
