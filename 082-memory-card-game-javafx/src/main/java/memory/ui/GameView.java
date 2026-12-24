// 082-GameView.java
// Author: Furkan Yavuz Genç
// Description: The complete screen: the header with counters, the board and
// the message at the end.

package memory.ui;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.beans.binding.Bindings;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.util.Duration;
import memory.game.Card;
import memory.game.Difficulty;
import memory.game.MemoryGame;

import java.util.Random;

public class GameView extends BorderPane {

    private static final Duration LOOK_TIME = Duration.millis(900);

    private final ComboBox<Difficulty> difficultyBox = new ComboBox<>();
    private final Label status = new Label();
    private final Label message = new Label();

    private final IntegerProperty seconds = new SimpleIntegerProperty();
    private final Timeline clock = new Timeline(new KeyFrame(Duration.seconds(1),
            _ -> seconds.set(seconds.get() + 1)));

    private MemoryGame game;
    private Runnable onResize = () -> { };

    public GameView() {

        difficultyBox.getItems().addAll(Difficulty.values());
        difficultyBox.setValue(Difficulty.MEDIUM);
        difficultyBox.setOnAction(_ -> startGame());

        Button newGame = new Button("New game");
        newGame.setOnAction(_ -> startGame());

        clock.setCycleCount(Animation.INDEFINITE);

        HBox header = new HBox(12, difficultyBox, newGame, status);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(0, 0, 14, 0));

        status.setStyle("-fx-font-size: 14px;");
        message.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        message.setPadding(new Insets(14, 0, 0, 0));

        setTop(header);
        setBottom(message);
        setPadding(new Insets(18));
        setStyle("-fx-background-color: #eef2f5;");

        startGame();
    }

    // The window must change its size when the board becomes larger.
    public void setOnResize(Runnable action) {
        onResize = action;
    }

    public MemoryGame game() {
        return game;
    }

    private void startGame() {

        game = new MemoryGame(difficultyBox.getValue(), new Random());
        clock.stop();
        seconds.set(0);
        message.setText("Find all pairs. The time starts with the first card.");

        // The text changes automatically with each of the three properties.
        status.textProperty().bind(Bindings.format("Moves: %d     Pairs: %d / %d     Time: %d s",
                game.movesProperty(), game.foundPairsProperty(), game.difficulty().pairs(), seconds));

        GridPane board = new GridPane(10, 10);
        board.setAlignment(Pos.CENTER);

        for (int i = 0; i < game.cards().size(); i++) {

            Card card = game.cards().get(i);
            CardView view = new CardView(card);
            view.setOnMouseClicked(_ -> open(card));
            board.add(view, i % game.difficulty().columns(), i / game.difficulty().columns());
        }

        setCenter(board);
        onResize.run();
    }

    private void open(Card card) {

        MemoryGame current = game;
        MemoryGame.Result result = current.open(card);

        if (result == MemoryGame.Result.FIRST_CARD) {
            clock.play();
        }

        if (result == MemoryGame.Result.NO_MATCH) {
            // Never use Thread.sleep here, it would freeze the whole window.
            PauseTransition pause = new PauseTransition(LOOK_TIME);
            pause.setOnFinished(_ -> current.closeWrongCards());
            pause.play();
        }

        if (current.isWon() && result == MemoryGame.Result.MATCH) {
            clock.stop();
            message.setText("You found all pairs! Rating: " + current.stars() + " of 3 stars");
        }
    }
}
