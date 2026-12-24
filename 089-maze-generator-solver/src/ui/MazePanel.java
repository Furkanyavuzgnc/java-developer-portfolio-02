// 089-MazePanel.java
// Author: Furkan Yavuz Genç
// Description: Draws the maze, the visited cells and the path. A timer shows
// the search step by step.

package ui;

import maze.Cell;
import maze.Maze;
import maze.Solution;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.util.List;

class MazePanel extends JPanel {

    private static final int MARGIN = 12;

    private final int cellSize;
    private final Timer timer = new Timer(15, _ -> showMore());

    private Maze maze;
    private Solution solution;
    private int shown;
    private Runnable onFinished = () -> { };

    MazePanel(Maze maze, int cellSize) {

        this.maze = maze;
        this.cellSize = cellSize;
        setPreferredSize(new Dimension(maze.columns() * cellSize + 2 * MARGIN, maze.rows() * cellSize + 2 * MARGIN));
        setBackground(Color.WHITE);
    }

    void setMaze(Maze newMaze) {
        timer.stop();
        maze = newMaze;
        solution = null;
        repaint();
    }

    void animate(Solution newSolution, Runnable finished) {
        solution = newSolution;
        onFinished = finished;
        shown = 0;
        timer.start();
    }

    private void showMore() {

        // Large searches show several cells per frame, so they also end soon.
        shown = Math.min(solution.visited().size(), shown + Math.max(1, solution.visited().size() / 250));

        if (shown == solution.visited().size()) {
            timer.stop();
            onFinished.run();
        }

        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {

        super.paintComponent(graphics);

        Graphics2D g = (Graphics2D) graphics;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(MARGIN, MARGIN);

        if (solution != null) {
            drawVisited(g);
        }

        fill(g, maze.start(), new Color(80, 170, 90));
        fill(g, maze.goal(), new Color(220, 80, 70));
        drawWalls(g);

        if (solution != null && shown == solution.visited().size()) {
            drawPath(g);
        }
    }

    // The color changes from light to dark, so the order becomes visible.
    private void drawVisited(Graphics2D g) {

        List<Cell> visited = solution.visited();

        for (int i = 0; i < shown; i++) {
            float part = (float) i / visited.size();
            fill(g, visited.get(i), new Color(0.85f - 0.4f * part, 0.92f - 0.25f * part, 1f - 0.1f * part));
        }
    }

    private void fill(Graphics2D g, Cell cell, Color color) {
        g.setColor(color);
        g.fillRect(cell.column() * cellSize, cell.row() * cellSize, cellSize, cellSize);
    }

    private void drawWalls(Graphics2D g) {

        g.setColor(new Color(50, 50, 60));
        g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawRect(0, 0, maze.columns() * cellSize, maze.rows() * cellSize);

        for (int column = 0; column < maze.columns(); column++) {
            for (int row = 0; row < maze.rows(); row++) {

                Cell cell = new Cell(column, row);
                int right = (column + 1) * cellSize;
                int bottom = (row + 1) * cellSize;

                if (!maze.isConnected(cell, new Cell(column + 1, row))) {
                    g.drawLine(right, row * cellSize, right, bottom);
                }
                if (!maze.isConnected(cell, new Cell(column, row + 1))) {
                    g.drawLine(column * cellSize, bottom, right, bottom);
                }
            }
        }
    }

    private void drawPath(Graphics2D g) {

        Path2D line = new Path2D.Double();

        for (Cell cell : solution.path()) {

            double x = (cell.column() + 0.5) * cellSize;
            double y = (cell.row() + 0.5) * cellSize;

            if (line.getCurrentPoint() == null) {
                line.moveTo(x, y);
            } else {
                line.lineTo(x, y);
            }
        }

        g.setColor(new Color(240, 140, 30));
        g.setStroke(new BasicStroke(cellSize / 4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(line);
    }
}
