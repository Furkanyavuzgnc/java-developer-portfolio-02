// 098-TileMove.java
// Author: Furkan Yavuz Genç
// Description: One step of a tile. If the tile was merged, it disappears
// after the step and the new tile takes its place.

package game2048.logic;

public record TileMove(Tile tile, Position from, Position to, boolean merged) {
}
