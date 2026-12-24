// 098-BoardPane.java
// Author: Furkan Yavuz Genç
// Description: The board. It shows the tiles and plays the animations of a
// turn.

package game2048.ui;

import game2048.logic.Game;
import game2048.logic.MoveResult;
import game2048.logic.Position;
import game2048.logic.Tile;
import game2048.logic.TileMove;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.HashMap;
import java.util.Map;

class BoardPane extends Pane {

    private static final Duration SLIDE = Duration.millis(110);

    private final Map<Long, TileView> views = new HashMap<>();
    private final Pane tileLayer = new Pane();

    private Animation running;

    BoardPane() {

        double size = TileView.offset(Game.SIZE);
        setPrefSize(size, size);
        setStyle("-fx-background-color: #b8ab9d; -fx-background-radius: 10;");

        for (int row = 0; row < Game.SIZE; row++) {
            for (int column = 0; column < Game.SIZE; column++) {
                Rectangle field = new Rectangle(TileView.offset(column), TileView.offset(row),
                        TileView.SIZE, TileView.SIZE);
                field.setArcWidth(12);
                field.setArcHeight(12);
                field.setFill(Color.web("#cbbfb2"));
                getChildren().add(field);
            }
        }

        getChildren().add(tileLayer);
    }

    // Show a board without any animation.
    void show(Map<Position, Tile> board) {

        finishAnimation();
        tileLayer.getChildren().clear();
        views.clear();
        board.forEach((position, tile) -> addTile(tile, position));
    }

    void play(MoveResult result) {

        // Fast players press the next key during the animation. The old
        // animation then jumps to its end.
        finishAnimation();

        ParallelTransition slides = new ParallelTransition();

        for (TileMove move : result.moves()) {
            TranslateTransition slide = new TranslateTransition(SLIDE, views.get(move.tile().id()));
            slide.setByX(TileView.offset(move.to().column()) - TileView.offset(move.from().column()));
            slide.setByY(TileView.offset(move.to().row()) - TileView.offset(move.from().row()));
            slide.setInterpolator(Interpolator.EASE_BOTH);
            slides.getChildren().add(slide);
        }

        slides.setOnFinished(_ -> {
            running = null;
            result.moves().stream().filter(TileMove::merged)
                    .forEach(move -> tileLayer.getChildren().remove(views.remove(move.tile().id())));
            result.createdByMerge().forEach((position, tile) -> scale(addTile(tile, position), 0.85));
            result.added().forEach((position, tile) -> scale(addTile(tile, position), 0.1));
        });

        running = slides;
        slides.play();
    }

    private void finishAnimation() {

        if (running != null) {
            Animation animation = running;

            // jumpTo the end does not call onFinished, so this is done here.
            animation.jumpTo(animation.getTotalDuration());
            animation.stop();
            animation.getOnFinished().handle(null);
        }
    }

    private TileView addTile(Tile tile, Position position) {

        TileView view = new TileView(tile, position);
        views.put(tile.id(), view);
        tileLayer.getChildren().add(view);
        return view;
    }

    private static void scale(TileView view, double start) {

        ScaleTransition grow = new ScaleTransition(Duration.millis(120), view);
        grow.setFromX(start);
        grow.setFromY(start);
        grow.setToX(1);
        grow.setToY(1);
        grow.play();
    }

    // Used to check that the view and the game show the same tiles.
    int tileCount() {
        return views.size();
    }
}
