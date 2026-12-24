// 136-Tour.java
// Author: Furkan Yavuz Genç
// Description: An individual of the population: the order of all cities and
// its length.

package tsp;

record Tour(int[] order, double length) implements Comparable<Tour> {

    static Tour of(int[] order, DistanceTable distances) {
        return new Tour(order, distances.length(order));
    }

    @Override
    public int compareTo(Tour other) {
        return Double.compare(length, other.length);
    }
}
