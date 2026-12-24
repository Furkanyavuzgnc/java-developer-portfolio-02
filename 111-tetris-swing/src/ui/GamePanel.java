// 111-GamePanel.java
// Author: Furkan Yavuz Genç
// Description: Draws the field, the preview and the points.

package ui;

import tetris.Game;
import tetris.Piece;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.util.List;

class GamePanel extends JPanel {

    private static final int CELL = 28;
    private static final int FIELD_X = 130;
    private static final int FIELD_Y = 20;
    private static final int FIELD_WIDTH = Game.WIDTH * CELL;
    private static final int FIELD_HEIGHT = Game.HEIGHT * CELL;

    private Game game;
    private boolean paused;

    GamePanel() {
        setPreferredSize(new Dimension(FIELD_X + FIELD_WIDTH + 130, FIELD_HEIGHT + 2 * FIELD_Y));
        setBackground(new Color(28, 30, 40));
    }

    void show(Game newGame, boolean isPaused) {
        game = newGame;
        paused = isPaused;
        repaint();
    }

    private static Color color(Piece piece) {
        return switch (piece) {
            case I -> new Color(80, 200, 220);
            case O -> new Color(240, 205, 70);
            case T -> new Color(170, 100, 205);
            case S -> new Color(110, 195, 95);
            case Z -> new Color(225, 85, 85);
            case J -> new Color(80, 115, 220);
            case L -> new Color(240, 150, 60);
        };
    }

    @Override
    protected void paintComponent(Graphics graphics) {

        super.paintComponent(graphics);

        if (game == null) {
            return;
        }

        Graphics2D g = (Graphics2D) graphics;
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        drawField(g);
        drawSides(g);

        if (paused) {
            drawMessage(g, "PAUSED", "Press P to continue");
        } else if (game.isOver()) {
            drawMessage(g, "GAME OVER", "Press Enter to play again");
        }
    }

    private void drawField(Graphics2D g) {

        g.setColor(new Color(16, 17, 24));
        g.fillRect(FIELD_X, FIELD_Y, FIELD_WIDTH, FIELD_HEIGHT);

        g.setColor(new Color(36, 38, 50));
        for (int x = 1; x < Game.WIDTH; x++) {
            g.drawLine(FIELD_X + x * CELL, FIELD_Y, FIELD_X + x * CELL, FIELD_Y + FIELD_HEIGHT);
        }
        for (int y = 1; y < Game.HEIGHT; y++) {
            g.drawLine(FIELD_X, FIELD_Y + y * CELL, FIELD_X + FIELD_WIDTH, FIELD_Y + y * CELL);
        }

        // Nobody should be able to plan the next moves during a pause.
        if (paused) {
            return;
        }

        for (int y = 0; y < Game.HEIGHT; y++) {
            for (int x = 0; x < Game.WIDTH; x++) {
                if (game.cell(x, y) != null) {
                    drawCell(g, FIELD_X + x * CELL, FIELD_Y + y * CELL, CELL, color(game.cell(x, y)));
                }
            }
        }

        if (!game.isOver()) {
            g.setColor(color(game.piece()));
            for (Point cell : game.ghostCells()) {
                if (cell.y >= 0) {
                    g.drawRect(FIELD_X + cell.x * CELL + 2, FIELD_Y + cell.y * CELL + 2, CELL - 5, CELL - 5);
                }
            }
            for (Point cell : game.pieceCells()) {
                if (cell.y >= 0) {
                    drawCell(g, FIELD_X + cell.x * CELL, FIELD_Y + cell.y * CELL, CELL, color(game.piece()));
                }
            }
        }
    }

    // A lighter edge at the top makes the cells look three-dimensional.
    private static void drawCell(Graphics2D g, int x, int y, int size, Color color) {
        g.setColor(color);
        g.fillRect(x + 1, y + 1, size - 2, size - 2);
        g.setColor(color.brighter());
        g.fillRect(x + 1, y + 1, size - 2, 3);
        g.setColor(color.darker());
        g.fillRect(x + 1, y + size - 4, size - 2, 3);
    }

    private void drawSides(Graphics2D g) {

        drawLabel(g, "HOLD", 20, 36);
        if (game.held() != null) {
            drawSmall(g, game.held(), 20, 50, game.canHold());
        }

        drawLabel(g, "SCORE", 20, 190);
        drawValue(g, game.score(), 214);
        drawLabel(g, "LINES", 20, 260);
        drawValue(g, game.lines(), 284);
        drawLabel(g, "LEVEL", 20, 330);
        drawValue(g, game.level(), 354);

        int right = FIELD_X + FIELD_WIDTH + 20;
        drawLabel(g, "NEXT", right, 36);
        List<Piece> preview = game.preview();
        for (int i = 0; i < preview.size(); i++) {
            drawSmall(g, preview.get(i), right, 50 + i * 80, true);
        }
    }

    private static void drawLabel(Graphics2D g, String text, int x, int y) {
        g.setColor(new Color(150, 155, 175));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        g.drawString(text, x, y);
    }

    private static void drawValue(Graphics2D g, int value, int y) {
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        g.drawString(String.valueOf(value), 20, y);
    }

    private static void drawSmall(Graphics2D g, Piece piece, int x, int y, boolean active) {
        for (Point cell : piece.cells(0)) {
            drawCell(g, x + cell.x * 20, y + cell.y * 20, 20, active ? color(piece) : Color.GRAY);
        }
    }

    private void drawMessage(Graphics2D g, String title, String text) {

        g.setColor(new Color(0, 0, 0, 170));
        g.fillRect(FIELD_X, FIELD_Y + 220, FIELD_WIDTH, 110);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
        drawCentered(g, title, FIELD_Y + 270);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        drawCentered(g, text, FIELD_Y + 300);
    }

    private static void drawCentered(Graphics2D g, String text, int y) {
        g.drawString(text, FIELD_X + (FIELD_WIDTH - g.getFontMetrics().stringWidth(text)) / 2, y);
    }
}
