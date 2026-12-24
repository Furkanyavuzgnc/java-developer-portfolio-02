// 098-Game.java
// Author: Furkan Yavuz Genç
// Description: The complete rules of the game. This class has no connection
// to JavaFX and can be tested without a window.

package game2048.logic;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class Game {

    public static final int SIZE = 4;
    public static final int GOAL = 2048;

    private static final int MAX_UNDO = 20;

    private record Memory(Map<Position, Tile> board, int score) {
    }

    private final Random random;
    private final Deque<Memory> history = new ArrayDeque<>();

    private Map<Position, Tile> board = new HashMap<>();
    private int score;
    private long nextId = 1;

    public Game(Random random) {
        this.random = random;
        addRandomTile();
        addRandomTile();
    }

    // Start with a given board. Zero means an empty field.
    public Game(int[][] values, Random random) {

        this.random = random;

        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                if (values[row][column] > 0) {
                    board.put(new Position(row, column), new Tile(nextId++, values[row][column]));
                }
            }
        }
    }

    public MoveResult move(Direction direction) {

        Map<Position, Tile> newBoard = new HashMap<>();
        Map<Position, Tile> created = new HashMap<>();
        List<TileMove> moves = new ArrayList<>();
        int points = 0;

        for (int line = 0; line < SIZE; line++) {

            int target = 0;
            Position lastPosition = null;

            for (int index = 0; index < SIZE; index++) {

                Position from = position(direction, line, index);
                Tile tile = board.get(from);

                if (tile == null) {
                    continue;
                }

                // Two equal tiles become one. A tile that was just created
                // cannot be merged again in the same turn.
                Tile last = lastPosition == null ? null : newBoard.get(lastPosition);

                if (last != null && last.value() == tile.value() && !created.containsKey(lastPosition)) {

                    Tile merged = new Tile(nextId++, tile.value() * 2);
                    newBoard.put(lastPosition, merged);
                    created.put(lastPosition, merged);
                    points += merged.value();

                    // The first tile may already be at its place, but it is
                    // also listed, because it disappears.
                    markAsMerged(moves, last, lastPosition);
                    moves.add(new TileMove(tile, from, lastPosition, true));
                    continue;
                }

                Position to = position(direction, line, target++);
                newBoard.put(to, tile);
                lastPosition = to;

                if (!to.equals(from)) {
                    moves.add(new TileMove(tile, from, to, false));
                }
            }
        }

        if (moves.isEmpty()) {
            return new MoveResult(List.of(), Map.of(), Map.of(), 0);
        }

        history.push(new Memory(board, score));

        if (history.size() > MAX_UNDO) {
            history.removeLast();
        }

        board = newBoard;
        score += points;
        return new MoveResult(List.copyOf(moves), Map.copyOf(created), addRandomTile(), points);
    }

    private static void markAsMerged(List<TileMove> moves, Tile tile, Position position) {

        for (int i = 0; i < moves.size(); i++) {
            if (moves.get(i).tile().equals(tile)) {
                moves.set(i, new TileMove(tile, moves.get(i).from(), position, true));
                return;
            }
        }

        moves.add(new TileMove(tile, position, position, true));
    }

    // Translate all directions to one: index 0 is the side to which the tiles
    // move. The rules above are therefore written only once.
    private static Position position(Direction direction, int line, int index) {
        return switch (direction) {
            case LEFT -> new Position(line, index);
            case RIGHT -> new Position(line, SIZE - 1 - index);
            case UP -> new Position(index, line);
            case DOWN -> new Position(SIZE - 1 - index, line);
        };
    }

    // Nine of ten new tiles have the value 2, the others have the value 4.
    private Map<Position, Tile> addRandomTile() {

        List<Position> free = new ArrayList<>();

        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                Position position = new Position(row, column);
                if (!board.containsKey(position)) {
                    free.add(position);
                }
            }
        }

        Position position = free.get(random.nextInt(free.size()));
        Tile tile = new Tile(nextId++, random.nextInt(10) == 0 ? 4 : 2);
        board.put(position, tile);
        return Map.of(position, tile);
    }

    // Return to the board before the last turn.
    public boolean undo() {

        if (history.isEmpty()) {
            return false;
        }

        Memory memory = history.pop();
        board = memory.board();
        score = memory.score();
        return true;
    }

    // The game is over when the board is full and no neighbours are equal.
    public boolean isOver() {

        if (board.size() < SIZE * SIZE) {
            return false;
        }

        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                int value = value(row, column);
                if (column + 1 < SIZE && value(row, column + 1) == value
                        || row + 1 < SIZE && value(row + 1, column) == value) {
                    return false;
                }
            }
        }

        return true;
    }

    public boolean hasReachedGoal() {
        return board.values().stream().anyMatch(tile -> tile.value() >= GOAL);
    }

    public int value(int row, int column) {
        Tile tile = board.get(new Position(row, column));
        return tile == null ? 0 : tile.value();
    }

    public Map<Position, Tile> board() {
        return Map.copyOf(board);
    }

    public int score() {
        return score;
    }
}
