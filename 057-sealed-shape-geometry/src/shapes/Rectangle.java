// 057-Rectangle.java
// Author: Furkan Yavuz Genç
// Description: A rectangle that is defined by its width and height.

package shapes;

public record Rectangle(double width, double height) implements Shape {

    public Rectangle {
        Shape.requirePositive(width, height);
    }
}
