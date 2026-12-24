// 125-SpatialGrid.java
// Author: Furkan Yavuz Genç
// Description: Divides the world into cells, so that a bird only has to look
// at birds nearby.

package flock;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/*
 * Without this grid, 5000 birds would need 25 million comparisons per picture.
 *
 * The birds are sorted by cell in a single array (counting sort). starts[c] is
 * the first bird of cell c. This needs no lists and creates little garbage.
 */
final class SpatialGrid {

    private int columns;
    private int rows;
    private double cellWidth;
    private double cellHeight;
    private int[] starts = new int[0];
    private Boid[] sorted = new Boid[0];

    void rebuild(List<Boid> boids, double width, double height, double radius) {

        // Cells are at least as large as the radius. The world is a ring, so a
        // whole number of cells must fit into it.
        columns = Math.max(1, (int) (width / radius));
        rows = Math.max(1, (int) (height / radius));
        cellWidth = width / columns;
        cellHeight = height / rows;

        if (starts.length != columns * rows + 1) {
            starts = new int[columns * rows + 1];
        } else {
            Arrays.fill(starts, 0);
        }
        if (sorted.length != boids.size()) {
            sorted = new Boid[boids.size()];
        }

        // Count, calculate the end of each cell, then fill from the end.
        for (Boid boid : boids) {
            starts[cellOf(boid)]++;
        }
        for (int i = 1; i < starts.length; i++) {
            starts[i] += starts[i - 1];
        }
        for (Boid boid : boids) {
            sorted[--starts[cellOf(boid)]] = boid;
        }
    }

    private int cellOf(Boid boid) {
        return row(boid) * columns + column(boid);
    }

    private int column(Boid boid) {
        return Math.clamp((int) (boid.x / cellWidth), 0, columns - 1);
    }

    private int row(Boid boid) {
        return Math.clamp((int) (boid.y / cellHeight), 0, rows - 1);
    }

    // Visit the birds in the own cell and in the eight cells around it. This
    // can include birds that are too far away, but never forgets one.
    void visitNear(Boid boid, Consumer<Boid> action) {

        int column = column(boid);
        int row = row(boid);

        // With less than three cells, a cell must not be visited twice.
        int rangeX = Math.min(3, columns);
        int rangeY = Math.min(3, rows);

        for (int dy = 0; dy < rangeY; dy++) {
            for (int dx = 0; dx < rangeX; dx++) {
                int cell = Math.floorMod(row - 1 + dy, rows) * columns + Math.floorMod(column - 1 + dx, columns);
                for (int i = starts[cell]; i < starts[cell + 1]; i++) {
                    action.accept(sorted[i]);
                }
            }
        }
    }
}
