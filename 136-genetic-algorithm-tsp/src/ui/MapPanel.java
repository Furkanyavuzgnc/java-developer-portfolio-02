// 136-MapPanel.java
// Author: Furkan Yavuz Genç
// Description: Draws the cities, the best tour and a chart.

package ui;

import tsp.City;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.Locale;

class MapPanel extends JPanel {

    static final int MAP_WIDTH = 900;
    static final int MAP_HEIGHT = 560;
    private static final int CHART_HEIGHT = 110;

    private final EvolutionRunner runner;

    MapPanel(EvolutionRunner runner) {
        this.runner = runner;
        setPreferredSize(new Dimension(MAP_WIDTH, MAP_HEIGHT + CHART_HEIGHT));
        setBackground(new Color(246, 247, 250));
    }

    @Override
    protected void paintComponent(Graphics graphics) {

        super.paintComponent(graphics);

        // One snapshot for the whole picture, so all parts fit together.
        Snapshot state = runner.snapshot();
        Graphics2D g = (Graphics2D) graphics;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (state.cities().isEmpty()) {
            g.setColor(Color.GRAY);
            g.drawString("Click to add cities.", 20, 30);
            return;
        }

        drawTour(g, state);
        drawChart(g, state);

        g.setColor(new Color(40, 45, 60));
        g.drawString(String.format(Locale.ROOT, "%d cities   generation %d   best %.0f   average %.0f   "
                + "(nearest neighbor method: %.0f)", state.cities().size(), state.generation(), state.best(),
                state.average(), state.nearestNeighbor()), 14, 20);
    }

    private static void drawTour(Graphics2D g, Snapshot state) {

        Path2D path = new Path2D.Double();

        for (int i = 0; i < state.tour().length; i++) {
            City city = state.cities().get(state.tour()[i]);
            if (i == 0) {
                path.moveTo(city.x(), city.y());
            } else {
                path.lineTo(city.x(), city.y());
            }
        }
        path.closePath();

        g.setColor(new Color(52, 110, 180));
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(path);

        g.setColor(new Color(205, 70, 70));
        for (City city : state.cities()) {
            g.fill(new Ellipse2D.Double(city.x() - 4.5, city.y() - 4.5, 9, 9));
        }
    }

    // The length of the best tour over time. The orange line is the simple
    // method, so everybody can see when the evolution is better.
    private void drawChart(Graphics2D g, Snapshot state) {

        g.setColor(Color.WHITE);
        g.fill(new Rectangle2D.Double(0, MAP_HEIGHT, getWidth(), CHART_HEIGHT));

        List<Double> history = state.history();
        double max = Math.max(state.nearestNeighbor(), history.isEmpty() ? 0 : history.getFirst()) * 1.05;

        if (history.size() < 2 || max == 0) {
            return;
        }

        double bottom = MAP_HEIGHT + CHART_HEIGHT;
        Path2D line = new Path2D.Double();

        for (int i = 0; i < history.size(); i++) {
            double x = (double) i / (history.size() - 1) * getWidth();
            double y = bottom - history.get(i) / max * CHART_HEIGHT;
            if (i == 0) {
                line.moveTo(x, y);
            } else {
                line.lineTo(x, y);
            }
        }

        double simple = bottom - state.nearestNeighbor() / max * CHART_HEIGHT;
        g.setStroke(new BasicStroke(1));
        g.setColor(new Color(230, 150, 60));
        g.draw(new Rectangle2D.Double(0, simple, getWidth(), 0));
        g.setStroke(new BasicStroke(2));
        g.setColor(new Color(52, 110, 180));
        g.draw(line);
    }
}
