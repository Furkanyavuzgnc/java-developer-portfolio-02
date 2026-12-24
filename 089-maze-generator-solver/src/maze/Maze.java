// 089-Maze.java
// Author: Furkan Yavuz Genç
// Description: A maze as a graph: every cell knows which neighbouring cells
// can be reached.

package maze;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Maze {

    private final int columns;
    private final int rows;
    private final Map<Cell, Set<Cell>> passages = new HashMap<>();

    public Maze(int columns, int rows) {

        if (columns < 2 || rows < 2) {
            throw new IllegalArgumentException("A maze needs at least 2 x 2 cells.");
        }

        this.columns = columns;
        this.rows = rows;
    }

    public int columns() {
        return columns;
    }

    public int rows() {
        return rows;
    }

    public Cell start() {
        return new Cell(0, 0);
    }

    public Cell goal() {
        return new Cell(columns - 1, rows - 1);
    }

    // Remove the wall between two cells. A passage works in both directions.
    void connect(Cell first, Cell second) {
        passages.computeIfAbsent(first, _ -> new HashSet<>()).add(second);
        passages.computeIfAbsent(second, _ -> new HashSet<>()).add(first);
    }

    public boolean isConnected(Cell first, Cell second) {
        return passages.getOrDefault(first, Set.of()).contains(second);
    }

    // All cells beside a cell, no matter if there is a wall. The order is fixed:
    // right, down, left, up.
    public List<Cell> neighbours(Cell cell) {

        List<Cell> result = new ArrayList<>(4);
        addIfInside(result, cell.column() + 1, cell.row());
        addIfInside(result, cell.column(), cell.row() + 1);
        addIfInside(result, cell.column() - 1, cell.row());
        addIfInside(result, cell.column(), cell.row() - 1);
        return result;
    }

    private void addIfInside(List<Cell> result, int column, int row) {
        if (column >= 0 && column < columns && row >= 0 && row < rows) {
            result.add(new Cell(column, row));
        }
    }

    // Only the cells that can be reached with one step.
    public List<Cell> reachable(Cell cell) {
        return neighbours(cell).stream().filter(next -> isConnected(cell, next)).toList();
    }
}
