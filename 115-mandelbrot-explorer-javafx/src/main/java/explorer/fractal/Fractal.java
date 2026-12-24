// 115-Fractal.java
// Author: Furkan Yavuz Genç
// Description: Calculates how fast a point escapes.

package explorer.fractal;

/*
 * The formula z = z * z + c is repeated. If the distance from zero gets larger
 * than 2, z will certainly go to infinity. The number of steps until then
 * decides the color. Points that never escape are black.
 */
public sealed interface Fractal {

    // The result for points that do not escape.
    double INSIDE = -1;

    double iterations(double x, double y, int max);

    record Mandelbrot() implements Fractal {

        @Override
        public double iterations(double x, double y, int max) {

            // The two largest areas can be recognized with a simple formula.
            // This saves most of the time at the start view.
            double q = (x - 0.25) * (x - 0.25) + y * y;

            if (q * (q + (x - 0.25)) <= 0.25 * y * y || (x + 1) * (x + 1) + y * y <= 0.0625) {
                return INSIDE;
            }

            return repeat(0, 0, x, y, max);
        }
    }

    // For the Julia set, c is fixed and the point is the start value.
    record Julia(double cx, double cy) implements Fractal {

        @Override
        public double iterations(double x, double y, int max) {
            return repeat(x, y, cx, cy, max);
        }
    }

    private static double repeat(double startX, double startY, double cx, double cy, int max) {

        double x = startX;
        double y = startY;

        for (int i = 0; i < max; i++) {

            double xx = x * x;
            double yy = y * y;

            // A larger limit than 2 makes the smooth colors more exact.
            if (xx + yy > 256) {
                // Not only whole numbers, otherwise the colors have hard edges.
                double smooth = Math.log(Math.log(xx + yy) / 2 / Math.log(2)) / Math.log(2);
                return Math.max(0, i + 1 - smooth);
            }

            y = 2 * x * y + cy;
            x = xx - yy + cx;
        }

        return INSIDE;
    }
}
