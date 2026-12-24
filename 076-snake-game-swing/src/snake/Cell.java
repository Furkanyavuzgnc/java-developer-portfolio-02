// 076-Cell.java
// Author: Furkan Yavuz Genç
// Description: A position on the board.

package snake;

public record Cell(int x, int y) {

    public Cell next(Direction direction) {
        return new Cell(x + direction.dx(), y + direction.dy());
    }
}
