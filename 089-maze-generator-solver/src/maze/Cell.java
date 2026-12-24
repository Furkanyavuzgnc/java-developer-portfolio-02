// 089-Cell.java
// Author: Furkan Yavuz Genç
// Description: A position in the maze.

package maze;

public record Cell(int column, int row) {

    // The distance without diagonal steps.
    public int distanceTo(Cell other) {
        return Math.abs(column - other.column) + Math.abs(row - other.row);
    }
}
