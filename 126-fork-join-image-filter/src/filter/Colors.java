// 126-Colors.java
// Author: Furkan Yavuz Genç
// Description: Helper methods for colors that are stored in an int (red,
// green and blue with 8 bits each).

package filter;

final class Colors {

    private Colors() {
    }

    static int rgb(double red, double green, double blue) {
        return limit(red) << 16 | limit(green) << 8 | limit(blue);
    }

    // Filters can calculate values below 0 or above 255.
    private static int limit(double value) {
        return Math.clamp(Math.round(value), 0, 255);
    }

    static int gray(double brightness) {
        return rgb(brightness, brightness, brightness);
    }

    static double brightness(int color) {
        return 0.299 * (color >> 16 & 255) + 0.587 * (color >> 8 & 255) + 0.114 * (color & 255);
    }
}
