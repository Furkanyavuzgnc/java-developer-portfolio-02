// 059-Direction.java
// Author: Furkan Yavuz Genç
// Description: The four directions in which the player can move. Each
// direction knows its opposite.

package adventure;

public enum Direction {

    NORTH, EAST, SOUTH, WEST;

    public Direction opposite() {
        return values()[(ordinal() + 2) % values().length];
    }
}
