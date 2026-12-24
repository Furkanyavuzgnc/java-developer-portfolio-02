// 119-Matches.java
// Author: Furkan Yavuz Genç
// Description: A growing list of int positions. It avoids creating an
// Integer object for every result.

package search;

import java.util.Arrays;

public final class Matches {

    private int[] positions = new int[16];
    private int size;

    void add(int position) {
        if (size == positions.length) {
            positions = Arrays.copyOf(positions, size * 2);
        }
        positions[size++] = position;
    }

    public int size() {
        return size;
    }

    public int[] toArray() {
        return Arrays.copyOf(positions, size);
    }
}
