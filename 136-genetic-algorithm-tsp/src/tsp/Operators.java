// 136-Operators.java
// Author: Furkan Yavuz Genç
// Description: Crossover and mutation. The results are always valid tours
// that contain every city once.

package tsp;

import java.util.Random;

final class Operators {

    private Operators() {
    }

    /*
     * Order crossover: a part of the mother is copied to the same place. The
     * other cities follow in the order of the father.
     *
     *   mother  0 1 [2 3 4] 5 6        child  6 5 [2 3 4] 1 0
     *   father  6 5  4 3 2  1 0
     *
     * Simply cutting both tours in the middle would visit some cities twice
     * and others never.
     */
    static int[] crossover(int[] mother, int[] father, Random random) {

        int size = mother.length;
        int a = random.nextInt(size);
        int b = random.nextInt(size);
        int from = Math.min(a, b);
        int to = Math.max(a, b);

        int[] child = new int[size];
        boolean[] used = new boolean[size];

        for (int i = from; i <= to; i++) {
            child[i] = mother[i];
            used[mother[i]] = true;
        }

        int position = 0;

        for (int city : father) {
            if (!used[city]) {
                if (position == from) {
                    position = to + 1;
                }
                child[position++] = city;
            }
        }

        return child;
    }

    // Either turn a part of the tour around, which can remove a crossing, or
    // move a single city to another place.
    static void mutate(int[] tour, Random random) {

        int a = random.nextInt(tour.length);
        int b = random.nextInt(tour.length);

        if (random.nextBoolean()) {
            for (int i = Math.min(a, b), j = Math.max(a, b); i < j; i++, j--) {
                int swap = tour[i];
                tour[i] = tour[j];
                tour[j] = swap;
            }
        } else {
            int city = tour[a];
            if (a < b) {
                System.arraycopy(tour, a + 1, tour, a, b - a);
            } else {
                System.arraycopy(tour, b, tour, b + 1, a - b);
            }
            tour[b] = city;
        }
    }

    static int[] randomTour(int size, Random random) {
        int[] tour = new int[size];
        for (int i = 0; i < size; i++) {
            // Fisher-Yates shuffle
            int j = random.nextInt(i + 1);
            tour[i] = tour[j];
            tour[j] = i;
        }
        return tour;
    }
}
