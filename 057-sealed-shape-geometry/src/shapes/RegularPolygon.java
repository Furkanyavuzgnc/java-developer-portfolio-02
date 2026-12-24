// 057-RegularPolygon.java
// Author: Furkan Yavuz Genç
// Description: A polygon with equal sides and equal angles, such as a
// hexagon.

package shapes;

public record RegularPolygon(int sides, double sideLength) implements Shape {

    public RegularPolygon {

        Shape.requirePositive(sideLength);

        if (sides < 3) {
            throw new IllegalArgumentException("A polygon needs at least 3 sides.");
        }
    }
}
