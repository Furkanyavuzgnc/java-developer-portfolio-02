// 086-Level.java
// Author: Furkan Yavuz Genç
// Description: The three difficulty levels.

package minesweeper;

public enum Level {

    BEGINNER(9, 9, 10), INTERMEDIATE(16, 16, 40), EXPERT(30, 16, 99);

    private final int columns;
    private final int rows;
    private final int mines;

    Level(int columns, int rows, int mines) {
        this.columns = columns;
        this.rows = rows;
        this.mines = mines;
    }

    public int columns() {
        return columns;
    }

    public int rows() {
        return rows;
    }

    public int mines() {
        return mines;
    }
}
