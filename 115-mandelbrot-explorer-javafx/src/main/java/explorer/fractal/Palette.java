// 115-Palette.java
// Author: Furkan Yavuz Genç
// Description: Turns the number of iterations into a color.

package explorer.fractal;

public enum Palette {

    OCEAN(0.60, 0.75, 0.90),
    FIRE(0.00, 0.12, 0.25),
    FOREST(0.35, 0.10, 0.45),
    GRAY(0.00, 0.00, 0.00);

    private static final int SIZE = 1024;
    private static final int BLACK = 0xFF000000;

    private final int[] colors = new int[SIZE];

    // Three shifted cosine waves create a soft color circle.
    Palette(double red, double green, double blue) {
        for (int i = 0; i < SIZE; i++) {
            double position = (double) i / SIZE;
            colors[i] = BLACK | wave(position + red) << 16 | wave(position + green) << 8 | wave(position + blue);
        }
    }

    private static int wave(double position) {
        return (int) Math.round(255 * (0.5 - 0.5 * Math.cos(2 * Math.PI * position)));
    }

    // The square root slows down the color changes for large numbers.
    public int color(double iterations) {
        if (iterations == Fractal.INSIDE) {
            return BLACK;
        }
        double position = Math.sqrt(iterations) * 0.12;
        return colors[(int) ((position - Math.floor(position)) * SIZE)];
    }
}
