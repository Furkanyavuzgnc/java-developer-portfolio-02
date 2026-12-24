// 136-Snapshot.java
// Author: Furkan Yavuz Genç
// Description: The state of the evolution at one moment. The window only
// reads these objects.

package ui;

import tsp.City;

import java.util.List;

record Snapshot(List<City> cities, int[] tour, int generation, double best, double average, double nearestNeighbor,
                List<Double> history) {
}
