// 070-Pattern.java
// Author: Furkan Yavuz Genç
// Description: Famous start patterns. An "O" is a living cell and a dot is a
// dead cell.

package life;

public enum Pattern {

    GLIDER("Glider", """
            .O.
            ..O
            OOO"""),
    LIGHTWEIGHT_SPACESHIP("Spaceship", """
            .O..O
            O....
            O...O
            OOOO."""),
    PULSAR("Pulsar", """
            ..OOO...OOO..
            .............
            O....O.O....O
            O....O.O....O
            O....O.O....O
            ..OOO...OOO..
            .............
            ..OOO...OOO..
            O....O.O....O
            O....O.O....O
            O....O.O....O
            .............
            ..OOO...OOO.."""),
    GLIDER_GUN("Gosper Glider Gun", """
            ........................O...........
            ......................O.O...........
            ............OO......OO............OO
            ...........O...O....OO............OO
            OO........O.....O...OO..............
            OO........O...O.OO....O.O...........
            ..........O.....O.......O...........
            ...........O...O....................
            ............OO......................"""),
    R_PENTOMINO("R-Pentomino", """
            .OO
            OO.
            .O."""),
    ACORN("Acorn", """
            .O.....
            ...O...
            OO..OOO""");

    private final String title;
    private final String[] lines;

    Pattern(String title, String drawing) {
        this.title = title;
        this.lines = drawing.split("\n");
    }

    public int height() {
        return lines.length;
    }

    public int width() {
        return lines[0].length();
    }

    public boolean isAlive(int row, int column) {
        return lines[row].charAt(column) == 'O';
    }

    // The combo box shows this text.
    @Override
    public String toString() {
        return title;
    }
}
