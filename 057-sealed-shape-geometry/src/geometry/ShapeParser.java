// 057-ShapeParser.java
// Author: Furkan Yavuz Genç
// Description: Creates shapes from text commands such as "circle 5" or
// "triangle 3 4 5".

package geometry;

import shapes.Circle;
import shapes.Rectangle;
import shapes.RegularPolygon;
import shapes.Ring;
import shapes.Shape;
import shapes.Triangle;

import java.util.Arrays;
import java.util.Locale;

public final class ShapeParser {

    private ShapeParser() {
    }

    public static Shape parse(String text) {

        String[] parts = text.trim().toLowerCase(Locale.ROOT).split("\\s+");
        double[] sizes = parseSizes(Arrays.copyOfRange(parts, 1, parts.length));

        return switch (parts[0]) {
            case "circle" -> {
                requireCount(sizes, 1);
                yield new Circle(sizes[0]);
            }
            case "square" -> {
                requireCount(sizes, 1);
                yield new Rectangle(sizes[0], sizes[0]);
            }
            case "rectangle" -> {
                requireCount(sizes, 2);
                yield new Rectangle(sizes[0], sizes[1]);
            }
            case "triangle" -> {
                requireCount(sizes, 3);
                yield new Triangle(sizes[0], sizes[1], sizes[2]);
            }
            case "polygon" -> {
                requireCount(sizes, 2);

                if (sizes[0] != Math.rint(sizes[0])) {
                    throw new IllegalArgumentException("The number of sides must be a whole number.");
                }

                yield new RegularPolygon((int) sizes[0], sizes[1]);
            }
            case "ring" -> {
                requireCount(sizes, 2);
                yield new Ring(new Circle(sizes[0]), new Circle(sizes[1]));
            }
            default -> throw new IllegalArgumentException("Unknown shape: " + parts[0]);
        };
    }

    private static double[] parseSizes(String[] words) {

        try {
            return Arrays.stream(words).mapToDouble(Double::parseDouble).toArray();
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Sizes must be numbers, for example 2.5.");
        }
    }

    private static void requireCount(double[] sizes, int expected) {

        if (sizes.length != expected) {
            throw new IllegalArgumentException("This shape needs " + expected
                    + (expected == 1 ? " size" : " sizes") + ", but got " + sizes.length + ".");
        }
    }
}
