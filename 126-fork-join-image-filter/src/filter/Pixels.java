// 126-Pixels.java
// Author: Furkan Yavuz Genç
// Description: An image as an int array. Direct access is much faster than
// BufferedImage.getRGB.

package filter;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

public record Pixels(int width, int height, int[] data) {

    public static Pixels empty(int width, int height) {
        return new Pixels(width, height, new int[width * height]);
    }

    public static Pixels of(BufferedImage image) {

        // Convert every format to one int per pixel.
        BufferedImage copy = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = copy.createGraphics();
        g.drawImage(image, 0, 0, null);
        g.dispose();

        return new Pixels(copy.getWidth(), copy.getHeight(),
                ((DataBufferInt) copy.getRaster().getDataBuffer()).getData());
    }

    public BufferedImage toImage() {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, width, height, data, 0, width);
        return image;
    }

    // Outside of the image, the nearest pixel at the border is used.
    int at(int x, int y) {
        return data[Math.clamp(y, 0, height - 1) * width + Math.clamp(x, 0, width - 1)];
    }
}
