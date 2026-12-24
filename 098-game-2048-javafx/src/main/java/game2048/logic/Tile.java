// 098-Tile.java
// Author: Furkan Yavuz Genç
// Description: A tile with a value. Every tile has its own id, so the view
// can follow it across the board.

package game2048.logic;

public record Tile(long id, int value) {
}
