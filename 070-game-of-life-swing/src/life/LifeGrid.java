// 070-LifeGrid.java
// Author: Furkan Yavuz Genç
// Description: The rules of Conway's Game of Life on a grid whose edges are
// connected with each other.

package life;

import java.util.Random;

public class LifeGrid {

    private final int rows;
    private final int columns;

    // Two arrays: the next generation must not change the one that is read.
    private boolean[][] cells;
    private boolean[][] nextCells;

    // How many generations a cell has been alive. It is used for the color.
    private final int[][] ages;

    private int generation;

    public LifeGrid(int rows, int columns) {
        this.rows = rows;
        this.columns = columns;
        this.cells = new boolean[rows][columns];
        this.nextCells = new boolean[rows][columns];
        this.ages = new int[rows][columns];
    }

    public int rows() {
        return rows;
    }

    public int columns() {
        return columns;
    }

    public int generation() {
        return generation;
    }

    public boolean isAlive(int row, int column) {
        return cells[row][column];
    }

    public int age(int row, int column) {
        return ages[row][column];
    }

    // Positions outside of the grid are ignored, for example during dragging.
    public void setAlive(int row, int column, boolean alive) {

        if (row >= 0 && row < rows && column >= 0 && column < columns) {
            cells[row][column] = alive;
            ages[row][column] = 0;
        }
    }

    // Calculate the next generation.
    public void step() {

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {

                int neighbors = countNeighbors(row, column);

                // A living cell survives with 2 or 3 neighbors.
                // A dead cell is born with exactly 3 neighbors.
                boolean alive = neighbors == 3 || neighbors == 2 && cells[row][column];

                nextCells[row][column] = alive;
                ages[row][column] = alive && cells[row][column] ? ages[row][column] + 1 : 0;
            }
        }

        // Swap the arrays instead of creating a new one for each generation.
        boolean[][] old = cells;
        cells = nextCells;
        nextCells = old;
        generation++;
    }

    private int countNeighbors(int row, int column) {

        int count = 0;

        for (int rowOffset = -1; rowOffset <= 1; rowOffset++) {
            for (int columnOffset = -1; columnOffset <= 1; columnOffset++) {

                if (rowOffset == 0 && columnOffset == 0) {
                    continue;
                }

                // The remainder connects the left edge with the right edge
                // and the top with the bottom.
                int neighborRow = (row + rowOffset + rows) % rows;
                int neighborColumn = (column + columnOffset + columns) % columns;

                if (cells[neighborRow][neighborColumn]) {
                    count++;
                }
            }
        }

        return count;
    }

    public int population() {

        int count = 0;

        for (boolean[] row : cells) {
            for (boolean alive : row) {
                count += alive ? 1 : 0;
            }
        }

        return count;
    }

    public void clear() {

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                setAlive(row, column, false);
            }
        }

        generation = 0;
    }

    public void randomize(Random random) {

        clear();

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                setAlive(row, column, random.nextInt(4) == 0);
            }
        }
    }

    // Replace everything with a pattern in the center of the grid.
    public void load(Pattern pattern) {

        clear();

        int top = (rows - pattern.height()) / 2;
        int left = (columns - pattern.width()) / 2;

        for (int row = 0; row < pattern.height(); row++) {
            for (int column = 0; column < pattern.width(); column++) {
                if (pattern.isAlive(row, column)) {
                    setAlive(top + row, left + column, true);
                }
            }
        }
    }
}
