// 086-Minefield.java
// Author: Furkan Yavuz Genç
// Description: The rules of the game: placing mines, opening fields, setting
// flags and detecting the end.

package minesweeper;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;

public class Minefield {

    public enum State {
        READY, RUNNING, WON, LOST
    }

    public record Position(int column, int row) {
    }

    private static final class Field {
        private boolean mine;
        private boolean open;
        private boolean flag;
        private int neighbours;
    }

    private final Level level;
    private final Random random;
    private final Field[][] fields;

    private State state = State.READY;
    private int opened;
    private int flags;
    private Position exploded;

    public Minefield(Level level, Random random) {

        this.level = level;
        this.random = random;
        fields = new Field[level.columns()][level.rows()];

        for (Field[] column : fields) {
            for (int row = 0; row < column.length; row++) {
                column[row] = new Field();
            }
        }
    }

    // The mines are placed after the first click, so it never hits a mine.
    private void placeMines(Position first) {

        List<Position> free = new ArrayList<>();

        for (int column = 0; column < level.columns(); column++) {
            for (int row = 0; row < level.rows(); row++) {
                free.add(new Position(column, row));
            }
        }

        // The neighbours are also free, so the first click opens a whole area.
        free.remove(first);
        free.removeAll(neighbours(first));
        Collections.shuffle(free, random);

        for (Position position : free.subList(0, level.mines())) {
            field(position).mine = true;
            neighbours(position).forEach(neighbour -> field(neighbour).neighbours++);
        }
    }

    public void open(Position position) {

        if (isOver() || field(position).flag || field(position).open) {
            return;
        }

        if (state == State.READY) {
            placeMines(position);
            state = State.RUNNING;
        }

        if (field(position).mine) {
            exploded = position;
            state = State.LOST;
            return;
        }

        floodFill(position);

        // Flags are not necessary for winning.
        if (opened == level.columns() * level.rows() - level.mines()) {
            state = State.WON;
        }
    }

    // Open connected fields without neighbouring mines. A queue is used instead
    // of recursion, because a large area could cause a stack overflow.
    private void floodFill(Position start) {

        Deque<Position> queue = new ArrayDeque<>();
        openField(start);
        queue.add(start);

        while (!queue.isEmpty()) {

            Position position = queue.remove();

            if (field(position).neighbours > 0) {
                continue;
            }

            for (Position neighbour : neighbours(position)) {
                if (!field(neighbour).open && !field(neighbour).flag) {
                    openField(neighbour);
                    queue.add(neighbour);
                }
            }
        }
    }

    private void openField(Position position) {
        field(position).open = true;
        opened++;
    }

    public void toggleFlag(Position position) {

        if (isOver() || field(position).open) {
            return;
        }

        field(position).flag = !field(position).flag;
        flags += field(position).flag ? 1 : -1;
    }

    // Clicking on an open number opens all neighbours if enough flags are set.
    // A wrong flag is dangerous here, because a mine may be opened.
    public void openNeighbours(Position position) {

        if (isOver() || !field(position).open || field(position).neighbours == 0) {
            return;
        }

        long neighbourFlags = neighbours(position).stream().filter(this::isFlag).count();

        if (neighbourFlags == field(position).neighbours) {
            neighbours(position).forEach(this::open);
        }
    }

    public List<Position> neighbours(Position position) {

        List<Position> result = new ArrayList<>();

        for (int column = position.column() - 1; column <= position.column() + 1; column++) {
            for (int row = position.row() - 1; row <= position.row() + 1; row++) {

                Position neighbour = new Position(column, row);

                if (contains(neighbour) && !neighbour.equals(position)) {
                    result.add(neighbour);
                }
            }
        }

        return result;
    }

    public boolean contains(Position position) {
        return position.column() >= 0 && position.column() < level.columns()
                && position.row() >= 0 && position.row() < level.rows();
    }

    private Field field(Position position) {
        return fields[position.column()][position.row()];
    }

    public boolean isOpen(Position position) {
        return field(position).open;
    }

    public boolean isFlag(Position position) {
        return field(position).flag;
    }

    public int neighbourMines(Position position) {
        return field(position).neighbours;
    }

    // The mines are secret until the game is over.
    public boolean isVisibleMine(Position position) {
        return isOver() && field(position).mine;
    }

    public boolean isOver() {
        return state == State.WON || state == State.LOST;
    }

    public State state() {
        return state;
    }

    public Level level() {
        return level;
    }

    public int remainingMines() {
        return level.mines() - flags;
    }

    // The mine that ended the game, or null.
    public Position exploded() {
        return exploded;
    }
}
