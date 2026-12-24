// 103-TreePanel.java
// Author: Furkan Yavuz Genç
// Description: Draws a tree. Nodes glide to their new places when the tree
// changes.

package ui;

import avl.AvlTree;
import avl.AvlTree.Node;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.HashMap;
import java.util.Map;

class TreePanel extends JPanel {

    private static final int RADIUS = 19;
    private static final int FRAMES = 20;

    // Positions between 0 and 1, so they do not depend on the window size.
    private record Point(double x, double y) {
    }

    private final Timer timer = new Timer(20, _ -> nextFrame());

    private Node root;
    private int highlighted = Integer.MIN_VALUE;
    private Map<Integer, Point> from = Map.of();
    private Map<Integer, Point> to = Map.of();
    private int frame = FRAMES;

    TreePanel() {
        setPreferredSize(new Dimension(960, 470));
        setBackground(new Color(250, 250, 252));
    }

    void show(Node newRoot, int newHighlight) {

        // Start from the current places, even in the middle of an animation.
        Map<Integer, Point> current = new HashMap<>();
        to.keySet().forEach(key -> current.put(key, position(key)));

        Map<Integer, Point> next = new HashMap<>();
        place(newRoot, 0, 1, 0, next);

        root = newRoot;
        highlighted = newHighlight;
        from = current;
        to = next;
        frame = 0;
        timer.start();
    }

    // Each child gets one half of the width of its parent.
    private static void place(Node node, double left, double right, int depth, Map<Integer, Point> points) {
        if (node != null) {
            double middle = (left + right) / 2;
            points.put(node.key(), new Point(middle, depth));
            place(node.left(), left, middle, depth + 1, points);
            place(node.right(), middle, right, depth + 1, points);
        }
    }

    private void nextFrame() {
        if (++frame >= FRAMES) {
            frame = FRAMES;
            timer.stop();
        }
        repaint();
    }

    private Point position(int key) {

        Point end = to.get(key);
        Point start = from.getOrDefault(key, end);

        // Slow at the beginning and at the end, fast in the middle.
        double part = (double) frame / FRAMES;
        double smooth = part * part * (3 - 2 * part);

        return new Point(start.x() + (end.x() - start.x()) * smooth, start.y() + (end.y() - start.y()) * smooth);
    }

    private int pixelX(Point point) {
        return (int) (20 + point.x() * (getWidth() - 40));
    }

    private int pixelY(Point point) {
        return (int) (45 + point.y() * 68);
    }

    @Override
    protected void paintComponent(Graphics graphics) {

        super.paintComponent(graphics);

        Graphics2D g = (Graphics2D) graphics;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setStroke(new BasicStroke(2));

        if (root == null) {
            g.setColor(Color.GRAY);
            g.drawString("The tree is empty.", getWidth() / 2 - 50, getHeight() / 2);
            return;
        }

        drawEdges(g, root);
        drawNodes(g, root);
    }

    private void drawEdges(Graphics2D g, Node node) {

        Point start = position(node.key());

        for (Node child : new Node[]{node.left(), node.right()}) {
            if (child != null) {
                Point end = position(child.key());
                g.setColor(new Color(150, 155, 165));
                g.drawLine(pixelX(start), pixelY(start), pixelX(end), pixelY(end));
                drawEdges(g, child);
            }
        }
    }

    private void drawNodes(Graphics2D g, Node node) {

        if (node == null) {
            return;
        }

        int x = pixelX(position(node.key()));
        int y = pixelY(position(node.key()));
        int balance = node.balance();

        g.setColor(Math.abs(balance) > 1 ? new Color(215, 75, 65)
                : node.key() == highlighted ? new Color(240, 160, 40) : new Color(65, 115, 175));
        g.fillOval(x - RADIUS, y - RADIUS, 2 * RADIUS, 2 * RADIUS);

        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        drawCentered(g, String.valueOf(node.key()), x, y + 5);

        // The balance is written above the node.
        g.setColor(Math.abs(balance) > 1 ? new Color(215, 75, 65) : Color.GRAY);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        drawCentered(g, (balance > 0 ? "+" : "") + balance, x, y - RADIUS - 5);

        drawNodes(g, node.left());
        drawNodes(g, node.right());
    }

    private static void drawCentered(Graphics2D g, String text, int x, int y) {
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, x - metrics.stringWidth(text) / 2, y);
    }
}
