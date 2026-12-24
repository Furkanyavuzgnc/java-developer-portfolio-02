// 109-SampleImage.java
// Author: Furkan Yavuz Genç
// Description: Paints an example picture, so that the program can be tried
// without an own image.

package stego;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;

public final class SampleImage {

    private SampleImage() {
    }

    public static BufferedImage create() {

        int width = 480;
        int height = 300;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setPaint(new GradientPaint(0, 0, new Color(60, 90, 160), 0, height, new Color(250, 190, 140)));
        g.fillRect(0, 0, width, height);

        g.setColor(new Color(255, 235, 180));
        g.fillOval(330, 60, 56, 56);

        // Three rows of mountains, the nearest one is the darkest.
        for (int layer = 0; layer < 3; layer++) {
            Path2D mountains = new Path2D.Double();
            mountains.moveTo(0, height);
            for (int x = 0; x <= width; x += 4) {
                double wave = 28 * Math.sin(x / (38.0 - 6 * layer) + 2 * layer) + 14 * Math.sin(x / 13.0 + layer);
                mountains.lineTo(x, 175 + 38 * layer - wave);
            }
            mountains.lineTo(width, height);
            g.setColor(new Color(95 - 28 * layer, 95 - 24 * layer, 125 - 26 * layer));
            g.fill(mountains);
        }

        g.dispose();
        return image;
    }
}
