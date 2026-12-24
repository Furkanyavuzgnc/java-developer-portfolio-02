// 099-Direction.java
// Author: Furkan Yavuz Genç
// Description: The direction of an elevator or a passenger.

package elevator;

public enum Direction {

    UP(1), DOWN(-1), NONE(0);

    private final int step;

    Direction(int step) {
        this.step = step;
    }

    public int step() {
        return step;
    }

    public Direction opposite() {
        return switch (this) {
            case UP -> DOWN;
            case DOWN -> UP;
            case NONE -> NONE;
        };
    }
}
