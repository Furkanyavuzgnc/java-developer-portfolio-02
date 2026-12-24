// 057-Triangle.java
// Author: Furkan Yavuz Genç
// Description: A triangle that is defined by its three sides. Impossible
// triangles are rejected.

package shapes;

public record Triangle(double a, double b, double c) implements Shape {

    public Triangle {

        Shape.requirePositive(a, b, c);

        // Each side must be shorter than the other two sides together.
        if (a + b <= c || a + c <= b || b + c <= a) {
            throw new IllegalArgumentException("These sides cannot form a triangle.");
        }
    }
}
