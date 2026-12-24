// 057-SealedShapeGeometryApp.java
// Author: Furkan Yavuz Genç
// Description: A console application that keeps a list of shapes, shows
// their measurements and compares them.

import geometry.GeometryCalculator;
import geometry.ShapeParser;
import shapes.Circle;
import shapes.Rectangle;
import shapes.Shape;
import shapes.Triangle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

public class SealedShapeGeometryApp {

    private static final List<Shape> shapes = new ArrayList<>();

    public static void main(String[] args) {

        // Start with a few examples.
        shapes.add(new Circle(2));
        shapes.add(new Rectangle(3, 4));
        shapes.add(new Triangle(3, 4, 5));

        Scanner scanner = new Scanner(System.in);

        System.out.println("===== SEALED SHAPE GEOMETRY =====");
        showHelp();

        while (true) {

            System.out.print("\n> ");

            if (!scanner.hasNextLine()) {
                break;
            }

            String command = scanner.nextLine().trim();

            if (command.equalsIgnoreCase("exit")) {
                break;
            }

            try {
                run(command);
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }

        System.out.println("Goodbye!");
    }

    private static void run(String command) {

        switch (command.toLowerCase(Locale.ROOT)) {
            case "" -> { }
            case "help" -> showHelp();
            case "list" -> showShapes();
            case "clear" -> shapes.clear();
            default -> {

                // Everything else must be the description of a new shape.
                Shape shape = ShapeParser.parse(command);
                shapes.add(shape);
                System.out.println("Added:");
                showShape(shape);
            }
        }
    }

    private static void showHelp() {

        System.out.println("Add a shape:");
        System.out.println("  circle <radius>             square <side>");
        System.out.println("  rectangle <width> <height>  triangle <a> <b> <c>");
        System.out.println("  polygon <sides> <length>    ring <outer> <inner>");
        System.out.println("Other commands: list, clear, help, exit");
    }

    // Show all shapes from the largest to the smallest area.
    private static void showShapes() {

        if (shapes.isEmpty()) {
            System.out.println("There are no shapes.");
            return;
        }

        shapes.stream()
                .sorted(Comparator.comparingDouble(GeometryCalculator::area).reversed())
                .forEach(SealedShapeGeometryApp::showShape);

        double total = shapes.stream().mapToDouble(GeometryCalculator::area).sum();
        System.out.printf(Locale.ROOT, "Total area of %d shapes: %.2f%n", shapes.size(), total);
    }

    private static void showShape(Shape shape) {

        double area = GeometryCalculator.area(shape);
        double perimeter = GeometryCalculator.perimeter(shape);

        System.out.printf(Locale.ROOT, "  %-42s area %10.2f   perimeter %8.2f%n",
                GeometryCalculator.describe(shape), area, perimeter);
    }
}
