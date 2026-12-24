// 098-GameTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the rules without opening a window.

package game2048.logic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameTest {

    private static Game withFirstRow(String row) {
        int[][] values = new int[Game.SIZE][Game.SIZE];
        values[0] = Arrays.stream(row.split(" ")).mapToInt(Integer::parseInt).toArray();
        return new Game(values, new Random(1));
    }

    // The new random tile must be ignored when the row is compared.
    private static String firstRow(Game game, MoveResult result) {

        StringBuilder row = new StringBuilder();

        for (int column = 0; column < Game.SIZE; column++) {
            boolean isNew = result.added().containsKey(new Position(0, column));
            row.append(column == 0 ? "" : " ").append(isNew ? 0 : game.value(0, column));
        }

        return row.toString();
    }

    @ParameterizedTest
    @CsvSource({
            "0 0 0 2, 2 0 0 0, 0",
            "2 2 0 0, 4 0 0 0, 4",
            "2 0 0 2, 4 0 0 0, 4",
            "2 2 2 0, 4 2 0 0, 4",
            "2 2 2 2, 4 4 0 0, 8",
            "4 2 2 0, 4 4 0 0, 4",
            "2 4 0 4, 2 8 0 0, 8"
    })
    void movesAndMergesToTheLeft(String before, String after, int points) {

        Game game = withFirstRow(before);
        MoveResult result = game.move(Direction.LEFT);

        assertEquals(after, firstRow(game, result));
        assertEquals(points, result.points());
        assertEquals(points, game.score());
    }

    @Test
    void mergingStartsOnTheSideOfTheMove() {
        Game game = withFirstRow("2 2 2 0");
        assertEquals("0 0 2 4", firstRow(game, game.move(Direction.RIGHT)));
    }

    @Test
    void impossibleMovesDoNotAddATile() {

        Game game = withFirstRow("2 4 8 16");

        assertFalse(game.move(Direction.LEFT).isChange());
        assertFalse(game.move(Direction.UP).isChange());
        assertEquals(4, game.board().size());
        assertFalse(game.undo());
    }

    @Test
    void undoRestoresBoardAndScore() {

        Game game = withFirstRow("2 2 4 4");
        var before = game.board();
        game.move(Direction.LEFT);

        assertTrue(game.undo());
        assertEquals(before, game.board());
        assertEquals(0, game.score());
    }

    @Test
    void recognizesTheEndOfTheGame() {

        int[][] full = {{2, 4, 2, 4}, {4, 2, 4, 2}, {2, 4, 2, 4}, {4, 2, 4, 2}};
        assertTrue(new Game(full, new Random(1)).isOver());

        full[3][3] = 4;
        assertFalse(new Game(full, new Random(1)).isOver());
    }

    // The sum of all tiles only grows by the value of the new tile.
    @Test
    void randomGamesKeepTheSum() {

        for (int seed = 0; seed < 200; seed++) {

            Random random = new Random(seed);
            Game game = new Game(random);

            while (!game.isOver()) {

                int before = sum(game);
                MoveResult result = game.move(Direction.values()[random.nextInt(4)]);
                int added = result.added().values().stream().mapToInt(Tile::value).sum();

                assertEquals(before + added, sum(game));
            }
        }
    }

    private static int sum(Game game) {
        return game.board().values().stream().mapToInt(Tile::value).sum();
    }
}
