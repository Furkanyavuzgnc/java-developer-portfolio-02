// 098-TileView.java
// Author: Furkan Yavuz Genç
// Description: The picture of one tile. The color depends on the value.

package game2048.ui;

import game2048.logic.Position;
import game2048.logic.Tile;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

class TileView extends StackPane {

    static final int SIZE = 100;
    static final int GAP = 12;

    TileView(Tile tile, Position position) {

        Rectangle background = new Rectangle(SIZE, SIZE, color(tile.value()));
        background.setArcWidth(12);
        background.setArcHeight(12);

        String label = String.valueOf(tile.value());
        Text text = new Text(label);
        text.setFont(Font.font("System", FontWeight.BOLD, label.length() < 3 ? 42 : label.length() == 3 ? 34 : 27));
        text.setFill(tile.value() <= 4 ? Color.web("#5b5248") : Color.WHITE);

        getChildren().addAll(background, text);
        setLayoutX(offset(position.column()));
        setLayoutY(offset(position.row()));
    }

    // The distance of a column or row from the edge of the board.
    static double offset(int index) {
        return GAP + index * (SIZE + GAP);
    }

    // From yellow over red to violet: the hue changes with each doubling.
    private static Color color(int value) {

        int level = Integer.numberOfTrailingZeros(value);

        return switch (level) {
            case 1 -> Color.web("#eee4da");
            case 2 -> Color.web("#ede0c4");
            default -> Color.hsb((447 - 13 * Math.min(level, 14)) % 360, 0.62, 0.92);
        };
    }
}
