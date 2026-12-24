// 136-DistanceTable.java
// Author: Furkan Yavuz Genç
// Description: All distances, calculated once. The algorithm needs them
// millions of times.

package tsp;

import java.util.List;

public final class DistanceTable {

    private final double[][] distances;

    public DistanceTable(List<City> cities) {
        distances = new double[cities.size()][cities.size()];
        for (int i = 0; i < distances.length; i++) {
            for (int j = 0; j < distances.length; j++) {
                distances[i][j] = cities.get(i).distanceTo(cities.get(j));
            }
        }
    }

    public int size() {
        return distances.length;
    }

    public double between(int a, int b) {
        return distances[a][b];
    }

    // The way back to the first city is included.
    public double length(int[] tour) {
        double sum = 0;
        for (int i = 0; i < tour.length; i++) {
            sum += distances[tour[i]][tour[(i + 1) % tour.length]];
        }
        return sum;
    }

    // A simple method to compare with: always go to the nearest new city.
    public int[] nearestNeighborTour() {

        int[] tour = new int[size()];
        boolean[] visited = new boolean[size()];

        for (int i = 1; i < tour.length; i++) {
            visited[tour[i - 1]] = true;
            int best = -1;
            for (int city = 0; city < size(); city++) {
                if (!visited[city] && (best < 0 || between(tour[i - 1], city) < between(tour[i - 1], best))) {
                    best = city;
                }
            }
            tour[i] = best;
        }

        return tour;
    }
}
