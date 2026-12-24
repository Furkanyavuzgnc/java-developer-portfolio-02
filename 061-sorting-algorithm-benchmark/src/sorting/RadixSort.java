// 061-RadixSort.java
// Author: Furkan Yavuz Genç
// Description: Sorts numbers byte by byte without comparing them with each
// other.

package sorting;

public class RadixSort implements SortAlgorithm {

    private static final int BUCKETS = 256;

    @Override
    public String name() {
        return "Radix Sort";
    }

    @Override
    public String complexity() {
        return "O(n)";
    }

    @Override
    public void sort(int[] values) {

        int[] source = values;
        int[] target = new int[values.length];

        // Four passes, from the lowest to the highest byte.
        for (int shift = 0; shift < 32; shift += 8) {

            int[] positions = new int[BUCKETS + 1];

            for (int value : source) {
                positions[bucket(value, shift) + 1]++;
            }

            for (int i = 0; i < BUCKETS; i++) {
                positions[i + 1] += positions[i];
            }

            for (int value : source) {
                target[positions[bucket(value, shift)]++] = value;
            }

            int[] swap = source;
            source = target;
            target = swap;
        }

        // After four passes the result is in the original array again.
    }

    // Flipping the sign bit puts negative numbers before positive ones.
    private int bucket(int value, int shift) {
        return ((value ^ Integer.MIN_VALUE) >>> shift) & (BUCKETS - 1);
    }
}
