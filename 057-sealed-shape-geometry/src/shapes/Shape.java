// 057-Shape.java
// Author: Furkan Yavuz Genç
// Description: A sealed interface: only the listed records are allowed to be
// shapes, so the compiler knows all of them.

package shapes;

public sealed interface Shape permits Circle, Rectangle, Triangle, RegularPolygon, Ring {

    // Shared check for the constructors of all shapes.
    static void requirePositive(double... sizes) {

        for (double size : sizes) {
            if (!(size > 0) || Double.isInfinite(size)) {
                throw new IllegalArgumentException("All sizes must be positive numbers.");
            }
        }
    }
}
