// 057-GeometryCalculator.java
// Author: Furkan Yavuz Genç
// Description: Calculates area, perimeter and a description for every shape
// with pattern matching instead of methods in each class.

package geometry;

import shapes.Circle;
import shapes.Rectangle;
import shapes.RegularPolygon;
import shapes.Ring;
import shapes.Shape;
import shapes.Triangle;

import java.util.Locale;

public final class GeometryCalculator {

    private GeometryCalculator() {
    }

    // The switch has no default branch. If a new shape is added to the sealed
    // interface, this code does not compile until the shape is handled here.
    public static double area(Shape shape) {

        return switch (shape) {
            case Circle(double radius) -> Math.PI * radius * radius;
            case Rectangle(double width, double height) -> width * height;
            case Triangle(double a, double b, double c) -> heron(a, b, c);
            case RegularPolygon(int sides, double length) ->
                    sides * length * length / (4 * Math.tan(Math.PI / sides));

            // Nested record patterns read the two radii directly.
            case Ring(Circle(double outer), Circle(double inner)) ->
                    Math.PI * (outer * outer - inner * inner);
        };
    }

    public static double perimeter(Shape shape) {

        return switch (shape) {
            case Circle(double radius) -> 2 * Math.PI * radius;
            case Rectangle(double width, double height) -> 2 * (width + height);
            case Triangle(double a, double b, double c) -> a + b + c;
            case RegularPolygon(int sides, double length) -> sides * length;
            case Ring(Circle outer, Circle inner) -> perimeter(outer) + perimeter(inner);
        };
    }

    // Guards (when) select special cases. The order of the cases matters.
    public static String describe(Shape shape) {

        return switch (shape) {
            case Circle(double r) -> text("Circle with radius %.2f", r);
            case Rectangle(double w, double h) when w == h -> text("Square with side %.2f", w);
            case Rectangle(double w, double h) -> text("Rectangle %.2f x %.2f", w, h);
            case Triangle(double a, double b, double c) when a == b && b == c ->
                    text("Equilateral triangle with side %.2f", a);
            case Triangle t when isRight(t) ->
                    text("Right triangle %.2f, %.2f, %.2f", t.a(), t.b(), t.c());
            case Triangle(double a, double b, double c) ->
                    text("Triangle %.2f, %.2f, %.2f", a, b, c);
            case RegularPolygon(int n, double s) ->
                    text("Regular polygon with %d sides of %.2f", n, s);
            case Ring(Circle(double outer), Circle(double inner)) ->
                    text("Ring with radii %.2f and %.2f", outer, inner);
        };
    }

    // Heron's formula needs only the three sides.
    private static double heron(double a, double b, double c) {
        double half = (a + b + c) / 2;
        return Math.sqrt(half * (half - a) * (half - b) * (half - c));
    }

    // Pythagoras: the longest side squared equals the sum of the other squares.
    private static boolean isRight(Triangle t) {

        double longest = Math.max(t.a(), Math.max(t.b(), t.c()));
        double squares = t.a() * t.a() + t.b() * t.b() + t.c() * t.c();

        return Math.abs(squares - 2 * longest * longest) < 1e-9 * squares;
    }

    private static String text(String format, Object... values) {
        return String.format(Locale.ROOT, format, values);
    }
}
