// 089-DisjointSets.java
// Author: Furkan Yavuz Genç
// Description: Manages groups of numbers. It quickly answers whether two
// numbers are in the same group.

package maze;

class DisjointSets {

    private final int[] parents;
    private final int[] sizes;

    DisjointSets(int count) {

        parents = new int[count];
        sizes = new int[count];

        for (int i = 0; i < count; i++) {
            parents[i] = i;
            sizes[i] = 1;
        }
    }

    // Follow the parents to the representative of the group. The way is
    // shortened at the same time, so the next search is faster.
    int find(int item) {

        while (parents[item] != item) {
            parents[item] = parents[parents[item]];
            item = parents[item];
        }

        return item;
    }

    // Join two groups. Returns false when they were already joined.
    boolean union(int first, int second) {

        int a = find(first);
        int b = find(second);

        if (a == b) {
            return false;
        }

        int large = sizes[a] >= sizes[b] ? a : b;
        int small = large == a ? b : a;
        parents[small] = large;
        sizes[large] += sizes[small];
        return true;
    }
}
