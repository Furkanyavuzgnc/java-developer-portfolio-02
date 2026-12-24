// 138-RingBuffer.java
// Author: Furkan Yavuz Genç
// Description: A queue with a fixed size and a mistake that only appears
// after a certain sequence of calls.

package examples;

final class RingBuffer {

    private final int[] values;
    private int first;
    private int count;

    RingBuffer(int capacity) {
        values = new int[capacity];
    }

    boolean add(int value) {
        if (count == values.length) {
            return false;
        }
        values[(first + count) % values.length] = value;
        count++;
        return true;
    }

    // Mistake: "first" is not set back to 0 at the end of the array.
    Integer remove() {
        if (count == 0) {
            return null;
        }
        int value = values[first];
        first++;
        count--;
        return value;
    }
}
