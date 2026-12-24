// 111-Piece.java
// Author: Furkan Yavuz Genç
// Description: The seven pieces with their four rotations.

package tetris;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

public enum Piece {

    I(4, "....", "####", "....", "...."),
    O(2, "##", "##"),
    T(3, ".#.", "###", "..."),
    S(3, ".##", "##.", "..."),
    Z(3, "##.", ".##", "..."),
    J(3, "#..", "###", "..."),
    L(3, "..#", "###", "...");

    private final int size;
    private final List<List<Point>> rotations = new ArrayList<>();

    Piece(int size, String... rows) {

        this.size = size;
        List<Point> cells = new ArrayList<>();

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if (rows[y].charAt(x) == '#') {
                    cells.add(new Point(x, y));
                }
            }
        }

        // Turning the square clockwise moves (x, y) to (size - 1 - y, x).
        for (int i = 0; i < 4; i++) {
            rotations.add(List.copyOf(cells));
            cells = cells.stream().map(cell -> new Point(size - 1 - cell.y, cell.x)).toList();
        }
    }

    public int size() {
        return size;
    }

    public List<Point> cells(int rotation) {
        return rotations.get(rotation);
    }
}
