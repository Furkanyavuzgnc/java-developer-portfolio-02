// 061-DataPattern.java
// Author: Furkan Yavuz Genç
// Description: Creates arrays with different patterns, because the order of
// the input changes the speed of many algorithms.

package benchmark;

import java.util.Random;

public enum DataPattern {

    RANDOM("Random") {
        @Override
        protected int value(int index, int size, Random random) {
            return random.nextInt();
        }
    },
    SORTED("Sorted") {
        @Override
        protected int value(int index, int size, Random random) {
            return index;
        }
    },
    REVERSED("Reversed") {
        @Override
        protected int value(int index, int size, Random random) {
            return size - index;
        }
    },
    NEARLY_SORTED("Nearly sorted") {
        @Override
        protected int value(int index, int size, Random random) {
            // About one percent of the values is at a wrong position.
            return random.nextInt(100) == 0 ? random.nextInt(size) : index;
        }
    },
    FEW_VALUES("Few values") {
        @Override
        protected int value(int index, int size, Random random) {
            return random.nextInt(10);
        }
    };

    private final String title;

    DataPattern(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }

    protected abstract int value(int index, int size, Random random);

    // The same seed always creates the same array, so the race is fair.
    public int[] create(int size, long seed) {

        Random random = new Random(seed);
        int[] values = new int[size];

        for (int i = 0; i < size; i++) {
            values[i] = value(i, size, random);
        }

        return values;
    }
}
