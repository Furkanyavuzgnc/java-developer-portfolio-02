// 109-Steganography.java
// Author: Furkan Yavuz Genç
// Description: Hides bytes in the lowest bits of the red, green and blue
// values.

package stego;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.util.zip.CRC32;

public final class Steganography {

    // Marker (4 bytes), length (4 bytes) and checksum (4 bytes)
    private static final int HEADER = 12;
    private static final int MARKER = 0x53544547;

    private Steganography() {
    }

    // The number of bytes that fit into the image.
    public static int capacity(BufferedImage image) {
        long bytes = 3L * image.getWidth() * image.getHeight() / 8 - HEADER;
        return Math.clamp(bytes, 0, Integer.MAX_VALUE - HEADER);
    }

    // Returns a new image. The original one is not changed.
    public static BufferedImage hide(BufferedImage image, byte[] data, String key) throws StegoException {

        if (data.length > capacity(image)) {
            throw new StegoException("The message needs " + data.length + " bytes, but the image has only space for "
                    + capacity(image) + ".");
        }

        CRC32 checksum = new CRC32();
        checksum.update(data);

        byte[] all = ByteBuffer.allocate(HEADER + data.length)
                .putInt(MARKER).putInt(data.length).putInt((int) checksum.getValue()).put(data).array();

        BufferedImage result = copy(image);
        PixelOrder order = order(result, key);

        for (long bit = 0; bit < 8L * all.length; bit++) {
            int value = all[(int) (bit / 8)] >> (7 - bit % 8) & 1;
            writeBit(result, order.position(bit), value);
        }

        return result;
    }

    public static byte[] reveal(BufferedImage image, String key) throws StegoException {

        BufferedImage source = copy(image);
        PixelOrder order = order(source, key);

        if (3L * source.getWidth() * source.getHeight() < 8L * HEADER) {
            throw new StegoException("The image is too small to contain a message.");
        }

        ByteBuffer header = ByteBuffer.wrap(read(source, order, 0, HEADER));
        boolean marked = header.getInt() == MARKER;
        int length = header.getInt();

        // Never trust a length from outside: it could be negative or huge.
        if (!marked || length < 0 || length > capacity(source)) {
            throw new StegoException("No message was found. The key may be wrong.");
        }

        byte[] data = read(source, order, HEADER, length);
        CRC32 checksum = new CRC32();
        checksum.update(data);

        if ((int) checksum.getValue() != header.getInt()) {
            throw new StegoException("The message is damaged. The image was changed after hiding it.");
        }

        return data;
    }

    private static PixelOrder order(BufferedImage image, String key) {
        return new PixelOrder(key, 3L * image.getWidth() * image.getHeight());
    }

    private static byte[] read(BufferedImage image, PixelOrder order, int start, int count) {

        byte[] result = new byte[count];

        for (long bit = 0; bit < 8L * count; bit++) {
            int value = readBit(image, order.position(8L * start + bit));
            result[(int) (bit / 8)] |= (byte) (value << (7 - bit % 8));
        }

        return result;
    }

    // A position means: pixel number * 3 + color (0 = blue, 1 = green, 2 = red).
    // Changing the lowest bit changes a color by at most 1 of 255.
    private static void writeBit(BufferedImage image, long position, int value) {

        int pixel = (int) (position / 3);
        int shift = (int) (position % 3) * 8;
        int x = pixel % image.getWidth();
        int y = pixel / image.getWidth();
        int color = image.getRGB(x, y);

        image.setRGB(x, y, color & ~(1 << shift) | value << shift);
    }

    private static int readBit(BufferedImage image, long position) {
        int pixel = (int) (position / 3);
        int color = image.getRGB(pixel % image.getWidth(), pixel / image.getWidth());
        return color >> (int) (position % 3) * 8 & 1;
    }

    // Use a simple format with 8 bits for each color. Images with a palette or
    // with a transparent background could not store every small change.
    private static BufferedImage copy(BufferedImage image) {

        BufferedImage result = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = result.createGraphics();
        g.drawImage(image, 0, 0, null);
        g.dispose();
        return result;
    }

    // Shows only the lowest bits: 0 becomes dark, 1 becomes bright.
    public static BufferedImage lowestBits(BufferedImage image) {

        BufferedImage result = copy(image);

        for (int y = 0; y < result.getHeight(); y++) {
            for (int x = 0; x < result.getWidth(); x++) {
                result.setRGB(x, y, (result.getRGB(x, y) & 0x010101) * 255);
            }
        }

        return result;
    }

    // The number of color values that are different.
    public static long countChanges(BufferedImage first, BufferedImage second) {

        BufferedImage a = copy(first);
        BufferedImage b = copy(second);
        long changes = 0;

        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                int difference = a.getRGB(x, y) ^ b.getRGB(x, y);
                byte[] colors = ByteBuffer.allocate(4).putInt(difference).array();
                for (int i = 1; i < 4; i++) {
                    changes += colors[i] != 0 ? 1 : 0;
                }
            }
        }

        return changes;
    }
}
