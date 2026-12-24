// 057-Circle.java
// Author: Furkan Yavuz Genç
// Description: A circle that is defined by its radius.

package shapes;

public record Circle(double radius) implements Shape {

    public Circle {
        Shape.requirePositive(radius);
    }
}
