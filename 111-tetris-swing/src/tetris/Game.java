// 111-Game.java
// Author: Furkan Yavuz Genç
// Description: The complete rules without any graphics.

package tetris;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class Game {

    public static final int WIDTH = 10;
    public static final int HEIGHT = 20;

    // Two invisible rows above the field, where new pieces start.
    private static final int HIDDEN = 2;

    private static final int[] LINE_POINTS = {0, 100, 300, 500, 800};

    // Small moves that are tried when a rotation does not fit.
    private static final int[][] KICKS = {{0, 0}, {-1, 0}, {1, 0}, {0, -1}, {-1, -1}, {1, -1}, {-2, 0}, {2, 0}};

    private final Piece[][] cells = new Piece[HEIGHT + HIDDEN][WIDTH];
    private final Bag bag;

    private Piece piece;
    private int rotation;
    private int pieceX;
    private int pieceY;

    private Piece held;
    private boolean holdUsed;

    private int score;
    private int lines;
    private boolean over;

    public Game(Random random) {
        bag = new Bag(random);
        spawn(bag.next());
    }

    private void spawn(Piece next) {

        piece = next;
        rotation = 0;
        pieceX = (WIDTH - next.size()) / 2;
        pieceY = 0;

        // No space for the new piece means that the tower is too high.
        over = !fits(pieceX, pieceY, rotation);
    }

    private boolean fits(int x, int y, int turned) {
        for (Point cell : piece.cells(turned)) {
            int column = x + cell.x;
            int row = y + cell.y;
            if (column < 0 || column >= WIDTH || row < 0 || row >= cells.length || cells[row][column] != null) {
                return false;
            }
        }
        return true;
    }

    public boolean moveLeft() {
        return move(-1);
    }

    public boolean moveRight() {
        return move(1);
    }

    private boolean move(int step) {
        if (over || !fits(pieceX + step, pieceY, rotation)) {
            return false;
        }
        pieceX += step;
        return true;
    }

    // Next to a wall, the piece is pushed aside so that it can still turn.
    public boolean rotate(boolean clockwise) {

        if (over) {
            return false;
        }

        int turned = (rotation + (clockwise ? 1 : 3)) % 4;

        for (int[] kick : KICKS) {
            if (fits(pieceX + kick[0], pieceY + kick[1], turned)) {
                pieceX += kick[0];
                pieceY += kick[1];
                rotation = turned;
                return true;
            }
        }

        return false;
    }

    // One step down. Returns false when the piece has landed.
    public boolean tick() {

        if (over) {
            return false;
        }
        if (fits(pieceX, pieceY + 1, rotation)) {
            pieceY++;
            return true;
        }

        lock();
        return false;
    }

    // The player presses the down key.
    public void softDrop() {
        if (tick()) {
            score++;
        }
    }

    public void hardDrop() {

        if (over) {
            return;
        }

        int target = ghostY();
        score += 2 * (target - pieceY);
        pieceY = target;
        lock();
    }

    // The row in which the piece would land.
    private int ghostY() {
        int y = pieceY;
        while (fits(pieceX, y + 1, rotation)) {
            y++;
        }
        return y;
    }

    // Put the piece aside, but only once until the next piece has landed.
    // Otherwise two pieces could be exchanged forever.
    public boolean hold() {

        if (over || holdUsed) {
            return false;
        }

        Piece next = held == null ? bag.next() : held;
        held = piece;
        spawn(next);
        holdUsed = true;
        return true;
    }

    private void lock() {

        for (Point cell : piece.cells(rotation)) {
            cells[pieceY + cell.y][pieceX + cell.x] = piece;
        }

        int cleared = removeFullLines();
        // The level before the clearing counts.
        score += LINE_POINTS[cleared] * level();
        lines += cleared;
        holdUsed = false;
        spawn(bag.next());
    }

    // Copy all rows that are not full to the bottom, starting from below.
    private int removeFullLines() {

        int target = cells.length - 1;

        for (int row = cells.length - 1; row >= 0; row--) {
            if (!isFull(cells[row])) {
                cells[target--] = cells[row];
            }
        }

        int cleared = target + 1;

        for (int row = 0; row < cleared; row++) {
            cells[row] = new Piece[WIDTH];
        }

        return cleared;
    }

    private static boolean isFull(Piece[] row) {
        for (Piece cell : row) {
            if (cell == null) {
                return false;
            }
        }
        return true;
    }

    // The color of a cell in the visible field, or null.
    public Piece cell(int x, int y) {
        return cells[y + HIDDEN][x];
    }

    // The cells of the falling piece. Cells above the field have a negative y.
    public List<Point> pieceCells() {
        return cellsAt(pieceY);
    }

    public List<Point> ghostCells() {
        return cellsAt(ghostY());
    }

    private List<Point> cellsAt(int y) {
        List<Point> result = new ArrayList<>();
        for (Point cell : piece.cells(rotation)) {
            result.add(new Point(pieceX + cell.x, y + cell.y - HIDDEN));
        }
        return result;
    }

    public Piece piece() {
        return piece;
    }

    public Piece held() {
        return held;
    }

    public boolean canHold() {
        return !holdUsed;
    }

    public List<Piece> preview() {
        return bag.preview();
    }

    public int score() {
        return score;
    }

    public int lines() {
        return lines;
    }

    public int level() {
        return lines / 10 + 1;
    }

    // The time between two steps gets 15 percent shorter with each level.
    public int delayMillis() {
        return (int) Math.max(50, 800 * Math.pow(0.85, level() - 1));
    }

    public boolean isOver() {
        return over;
    }
}
