// 115-View.java
// Author: Furkan Yavuz Genç
// Description: The visible part of the complex plane.

package explorer.fractal;

// centerX and centerY are in the middle of the window, scale is the size of
// one pixel.
public record View(double centerX, double centerY, double scale) {

    public static final View START = new View(-0.65, 0, 0.0036);

    // A double has only about 16 digits. Below this size, neighbouring pixels
    // would get the same number and the picture would consist of blocks.
    public static final double MIN_SCALE = 1e-16;
    private static final double MAX_SCALE = 0.02;

    public double x(double pixel, double width) {
        return centerX + (pixel - width / 2) * scale;
    }

    // The imaginary axis points up, but the pixels are counted downwards.
    public double y(double pixel, double height) {
        return centerY - (pixel - height / 2) * scale;
    }

    // The point below the mouse stays at the same place.
    public View zoom(double factor, double pixelX, double pixelY, double width, double height) {

        double newScale = Math.clamp(scale / factor, MIN_SCALE, MAX_SCALE);
        double x = x(pixelX, width);
        double y = y(pixelY, height);

        return new View(x - (pixelX - width / 2) * newScale, y + (pixelY - height / 2) * newScale, newScale);
    }

    public View move(double pixelsX, double pixelsY) {
        return new View(centerX - pixelsX * scale, centerY + pixelsY * scale, scale);
    }

    // How much larger than at the start?
    public double magnification() {
        return START.scale / scale;
    }

    // Deeper views have finer details and need more iterations.
    public int suggestedIterations() {
        return (int) (200 + 60 * Math.max(0, Math.log(magnification()) / Math.log(2)));
    }
}
