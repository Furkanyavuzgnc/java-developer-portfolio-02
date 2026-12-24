// 082-CardView.java
// Author: Furkan Yavuz Genç
// Description: Shows one card. It turns around when the state of the card
// changes.

package memory.ui;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.util.Duration;
import memory.game.Card;

class CardView extends StackPane {

    static final int SIZE = 84;
    private static final Duration HALF_TURN = Duration.millis(130);

    private final Rectangle background = new Rectangle(SIZE, SIZE);
    private final Node front;
    private final Text back = new Text("?");

    private Animation running;

    CardView(Card card) {

        front = Symbols.create(card.symbol());
        back.setFont(Font.font("System", FontWeight.BOLD, 34));
        back.setFill(Color.web("#ffffff", 0.7));

        background.setArcWidth(18);
        background.setArcHeight(18);

        getChildren().addAll(background, back, front);
        getStyleClass().add("card");
        showSide(false);

        card.stateProperty().addListener((_, _, state) -> {
            switch (state) {
                case OPEN -> turn(true);
                case HIDDEN -> turn(false);
                case MATCHED -> celebrate();
            }
        });
    }

    // Make the card narrow, change the picture and make it wide again.
    private void turn(boolean open) {

        ScaleTransition close = new ScaleTransition(HALF_TURN, this);
        close.setToX(0);
        close.setInterpolator(Interpolator.EASE_IN);
        close.setOnFinished(_ -> showSide(open));

        ScaleTransition reopen = new ScaleTransition(HALF_TURN, this);
        reopen.setToX(1);
        reopen.setInterpolator(Interpolator.EASE_OUT);

        play(new SequentialTransition(close, reopen));
    }

    private void celebrate() {

        // The second card may still be turning, so show its front directly.
        if (running != null) {
            running.stop();
        }

        showSide(true);
        setScaleX(1);
        background.setFill(Color.web("#dff2e1"));

        ScaleTransition jump = new ScaleTransition(Duration.millis(160), this);
        jump.setToX(1.12);
        jump.setToY(1.12);
        jump.setCycleCount(2);
        jump.setAutoReverse(true);
        play(jump);
    }

    private void play(Animation animation) {

        if (running != null) {
            running.stop();
        }

        running = animation;
        animation.play();
    }

    private void showSide(boolean open) {
        front.setVisible(open);
        back.setVisible(!open);
        background.setFill(open ? Color.WHITE : Color.web("#30638e"));
    }
}
