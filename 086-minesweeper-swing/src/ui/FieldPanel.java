// 086-FieldPanel.java
// Author: Furkan Yavuz Genç
// Description: Draws the minefield and translates mouse clicks into moves.

package ui;

import minesweeper.Minefield;
import minesweeper.Minefield.Position;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

class FieldPanel extends JPanel {

    private static final int SIZE = 30;

    // The classic colors of the numbers 1 to 8.
    private static final Color[] NUMBER_COLORS = {
            new Color(30, 80, 200), new Color(30, 130, 50), new Color(200, 40, 40), new Color(30, 30, 120),
            new Color(130, 30, 30), new Color(20, 130, 130), Color.BLACK, Color.GRAY};

    private Minefield minefield;

    FieldPanel(Minefield minefield, Runnable onMove) {

        setMinefield(minefield);

        // mousePressed reacts faster than mouseClicked, which ignores
        // clicks when the mouse moves a little.
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {

                Position position = new Position(event.getX() / SIZE, event.getY() / SIZE);

                if (!FieldPanel.this.minefield.contains(position)) {
                    return;
                }

                if (SwingUtilities.isRightMouseButton(event)) {
                    FieldPanel.this.minefield.toggleFlag(position);
                } else if (FieldPanel.this.minefield.isOpen(position)) {
                    FieldPanel.this.minefield.openNeighbours(position);
                } else {
                    FieldPanel.this.minefield.open(position);
                }

                onMove.run();
                repaint();
            }
        });
    }

    final void setMinefield(Minefield newMinefield) {
        minefield = newMinefield;
        setPreferredSize(new Dimension(newMinefield.level().columns() * SIZE, newMinefield.level().rows() * SIZE));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {

        super.paintComponent(graphics);

        Graphics2D g = (Graphics2D) graphics;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));

        for (int column = 0; column < minefield.level().columns(); column++) {
            for (int row = 0; row < minefield.level().rows(); row++) {
                drawField(g, new Position(column, row));
            }
        }
    }

    private void drawField(Graphics2D g, Position position) {

        int x = position.column() * SIZE;
        int y = position.row() * SIZE;
        boolean open = minefield.isOpen(position);

        g.setColor(position.equals(minefield.exploded()) ? new Color(230, 90, 80)
                : open ? new Color(235, 235, 230) : new Color(150, 170, 190));
        g.fillRoundRect(x + 1, y + 1, SIZE - 2, SIZE - 2, 6, 6);

        if (open) {
            int number = minefield.neighbourMines(position);
            if (number > 0) {
                g.setColor(NUMBER_COLORS[number - 1]);
                FontMetrics metrics = g.getFontMetrics();
                String text = String.valueOf(number);
                g.drawString(text, x + (SIZE - metrics.stringWidth(text)) / 2, y + 21);
            }
        } else if (minefield.isFlag(position)) {
            drawFlag(g, x, y);

            // Cross out wrong flags after the game.
            if (minefield.isOver() && !minefield.isVisibleMine(position)) {
                g.setColor(Color.BLACK);
                g.drawLine(x + 5, y + 5, x + SIZE - 6, y + SIZE - 6);
                g.drawLine(x + SIZE - 6, y + 5, x + 5, y + SIZE - 6);
            }
        } else if (minefield.isVisibleMine(position)) {
            g.setColor(new Color(40, 40, 40));
            g.fillOval(x + 8, y + 8, SIZE - 16, SIZE - 16);
        }
    }

    private static void drawFlag(Graphics2D g, int x, int y) {
        g.setColor(Color.DARK_GRAY);
        g.fillRect(x + 10, y + 6, 2, 18);
        g.setColor(new Color(210, 50, 40));
        g.fillPolygon(new int[]{x + 12, x + 23, x + 12}, new int[]{y + 6, y + 11, y + 16}, 3);
    }
}
