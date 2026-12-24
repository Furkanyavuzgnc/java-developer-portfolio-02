// 082-Difficulty.java
// Author: Furkan Yavuz Genç
// Description: The board sizes of the game.

package memory.game;

import java.util.Locale;

public enum Difficulty {

    EASY(4, 3), MEDIUM(4, 4), HARD(6, 5);

    private final int columns;
    private final int rows;

    Difficulty(int columns, int rows) {
        this.columns = columns;
        this.rows = rows;
    }

    public int columns() {
        return columns;
    }

    public int rows() {
        return rows;
    }

    public int pairs() {
        return columns * rows / 2;
    }

    @Override
    public String toString() {
        return name().charAt(0) + name().substring(1).toLowerCase(Locale.ROOT)
                + " (" + columns + " x " + rows + ")";
    }
}
