// 070-GridPanel.java
// Author: Furkan Yavuz Genç
// Description: Draws the grid and lets the user add or remove cells with the
// mouse.

package ui;

import life.LifeGrid;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class GridPanel extends JPanel {

    private static final int CELL_SIZE = 10;
    private static final Color BACKGROUND = new Color(18, 22, 33);
    private static final Color LINES = new Color(32, 38, 54);

    // New cells are bright and become darker with age.
    private static final Color[] AGE_COLORS = {
            new Color(255, 241, 150), new Color(255, 200, 90), new Color(240, 140, 80),
            new Color(200, 90, 110), new Color(130, 80, 160)};

    private final LifeGrid grid;
    private final Runnable onEdit;

    public GridPanel(LifeGrid grid, Runnable onEdit) {

        this.grid = grid;
        this.onEdit = onEdit;

        setPreferredSize(new Dimension(grid.columns() * CELL_SIZE + 1, grid.rows() * CELL_SIZE + 1));
        setBackground(BACKGROUND);

        CellPainter painter = new CellPainter();
        addMouseListener(painter);
        addMouseMotionListener(painter);
    }

    // The first click decides whether dragging draws or erases cells.
    private class CellPainter extends MouseAdapter {

        private boolean drawing;

        @Override
        public void mousePressed(MouseEvent event) {

            int row = Math.floorDiv(event.getY(), CELL_SIZE);
            int column = Math.floorDiv(event.getX(), CELL_SIZE);

            if (row < grid.rows() && column < grid.columns()) {
                drawing = !grid.isAlive(row, column);
                paintCell(event);
            }
        }

        @Override
        public void mouseDragged(MouseEvent event) {
            paintCell(event);
        }

        private void paintCell(MouseEvent event) {
            grid.setAlive(Math.floorDiv(event.getY(), CELL_SIZE),
                    Math.floorDiv(event.getX(), CELL_SIZE), drawing);
            onEdit.run();
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {

        // This call clears the old picture.
        super.paintComponent(graphics);

        graphics.setColor(LINES);

        for (int row = 0; row <= grid.rows(); row++) {
            graphics.drawLine(0, row * CELL_SIZE, grid.columns() * CELL_SIZE, row * CELL_SIZE);
        }
        for (int column = 0; column <= grid.columns(); column++) {
            graphics.drawLine(column * CELL_SIZE, 0, column * CELL_SIZE, grid.rows() * CELL_SIZE);
        }

        for (int row = 0; row < grid.rows(); row++) {
            for (int column = 0; column < grid.columns(); column++) {

                if (grid.isAlive(row, column)) {
                    int color = Math.min(grid.age(row, column) / 2, AGE_COLORS.length - 1);
                    graphics.setColor(AGE_COLORS[color]);
                    graphics.fillRect(column * CELL_SIZE + 1, row * CELL_SIZE + 1,
                            CELL_SIZE - 1, CELL_SIZE - 1);
                }
            }
        }
    }
}
