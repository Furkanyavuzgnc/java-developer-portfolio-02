// 082-Symbols.java
// Author: Furkan Yavuz Genç
// Description: Draws the pictures of the cards as shapes. Fifteen pictures
// come from five shapes and three colors.

package memory.ui;

import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.Shape;

final class Symbols {

    private static final Color[] COLORS = {Color.web("#d1495b"), Color.web("#00798c"), Color.web("#edae49")};

    private Symbols() {
    }

    static Shape create(int symbol) {

        // Neighbouring numbers differ in shape and in color.
        Shape shape = switch (symbol % 5) {
            case 0 -> new Circle(20);
            case 1 -> new Rectangle(36, 36);
            case 2 -> new Polygon(0, -22, 22, 18, -22, 18);
            case 3 -> star();
            default -> heart();
        };

        shape.setFill(COLORS[symbol % 3]);
        return shape;
    }

    // Ten corners: five far from the center and five close to it.
    private static Shape star() {

        Polygon star = new Polygon();

        for (int i = 0; i < 10; i++) {
            double radius = i % 2 == 0 ? 24 : 10;
            double angle = Math.toRadians(i * 36 - 90);
            star.getPoints().addAll(radius * Math.cos(angle), radius * Math.sin(angle));
        }

        return star;
    }

    private static Shape heart() {
        SVGPath heart = new SVGPath();
        heart.setContent("M 0 18 C -30 -4 -18 -24 0 -8 C 18 -24 30 -4 0 18 Z");
        return heart;
    }
}
