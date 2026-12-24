// 126-SampleImage.java
// Author: Furkan Yavuz Genç
// Description: Paints a colorful test image with some noise.

import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Random;

final class SampleImage {

    private SampleImage() {
    }

    static BufferedImage create(int width, int height) {

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, new Color(35, 70, 110), width, height, new Color(235, 190, 130)));
        g.fillRect(0, 0, width, height);

        Random random = new Random(126);

        for (int i = 0; i < 45; i++) {
            int size = height / 12 + random.nextInt(height / 4);
            g.setColor(new Color(random.nextInt(256), random.nextInt(256), random.nextInt(256), 170));
            int x = random.nextInt(width) - size / 2;
            int y = random.nextInt(height) - size / 2;
            if (i % 2 == 0) {
                g.fillOval(x, y, size, size);
            } else {
                g.fillRect(x, y, size, size);
            }
        }

        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SERIF, Font.BOLD, height / 5));
        g.drawString("Fork / Join", width / 10, height * 3 / 5);
        g.dispose();

        // Single black and white pixels, which the median filter can remove.
        for (int i = 0; i < width * height / 200; i++) {
            image.setRGB(random.nextInt(width), random.nextInt(height), random.nextBoolean() ? 0xFFFFFF : 0);
        }

        return image;
    }
}
