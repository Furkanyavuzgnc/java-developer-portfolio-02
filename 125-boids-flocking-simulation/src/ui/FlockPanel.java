// 125-FlockPanel.java
// Author: Furkan Yavuz Genç
// Description: Draws the birds and moves them 60 times per second.

package ui;

import flock.Boid;
import flock.Flock;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.util.Locale;

class FlockPanel extends JPanel {

    private static final Path2D BIRD = new Path2D.Double();

    static {
        BIRD.moveTo(7, 0);
        BIRD.lineTo(-4, 3.5);
        BIRD.lineTo(-2, 0);
        BIRD.lineTo(-4, -3.5);
        BIRD.closePath();
    }

    private final Flock flock;
    private final Timer timer = new Timer(16, _ -> nextFrame());
    private double stepMillis;

    FlockPanel(Flock flock) {

        this.flock = flock;
        setPreferredSize(new Dimension(1000, 640));
        setBackground(new Color(18, 24, 38));

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                flock.setPredator(event.getX(), event.getY());
            }

            @Override
            public void mouseDragged(MouseEvent event) {
                flock.setPredator(event.getX(), event.getY());
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                flock.setPredator(Double.NaN, Double.NaN);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                flock.resize(getWidth(), getHeight());
            }
        });
    }

    void setRunning(boolean running) {
        if (running) {
            timer.start();
        } else {
            timer.stop();
        }
    }

    private void nextFrame() {
        long start = System.nanoTime();
        flock.step();
        // Smooth the number, otherwise nobody could read it.
        stepMillis = stepMillis * 0.95 + (System.nanoTime() - start) / 1e6 * 0.05;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {

        super.paintComponent(graphics);

        Graphics2D g = (Graphics2D) graphics;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        AffineTransform original = g.getTransform();

        for (Boid boid : flock.boids()) {
            // The color shows the direction, so groups are easy to see.
            float hue = (float) (boid.direction() / (2 * Math.PI) + 0.5);
            g.setColor(Color.getHSBColor(hue, 0.55f, 1f));
            g.translate(boid.x(), boid.y());
            g.rotate(boid.direction());
            g.fill(BIRD);
            g.setTransform(original);
        }

        g.setColor(new Color(200, 210, 230));
        g.drawString(String.format(Locale.ROOT, "%d birds   order %.0f%%   %.1f ms per step",
                flock.boids().size(), 100 * flock.order(), stepMillis), 12, 20);
    }
}
