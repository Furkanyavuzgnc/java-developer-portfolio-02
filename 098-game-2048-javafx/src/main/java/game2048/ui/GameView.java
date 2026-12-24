// 098-GameView.java
// Author: Furkan Yavuz Genç
// Description: The complete screen with score, buttons and keyboard control.

package game2048.ui;

import game2048.logic.Direction;
import game2048.logic.Game;
import game2048.logic.MoveResult;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.Random;
import java.util.prefs.Preferences;

public class GameView extends VBox {

    private final Preferences preferences = Preferences.userRoot().node("java-portfolio/2048");
    private final BoardPane board = new BoardPane();
    private final Label scoreLabel = new Label();
    private final Label message = new Label();

    private Game game = new Game(new Random());
    private boolean goalShown;

    public GameView() {

        Button newGame = new Button("New game");
        newGame.setOnAction(_ -> startGame());

        Button undo = new Button("Undo");
        undo.setOnAction(_ -> undo());

        // Buttons would otherwise use the arrow keys for themselves.
        newGame.setFocusTraversable(false);
        undo.setFocusTraversable(false);

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);

        HBox header = new HBox(10, scoreLabel, space, undo, newGame);
        header.setAlignment(Pos.CENTER_LEFT);

        scoreLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        message.setStyle("-fx-font-size: 15px;");

        getChildren().addAll(header, board, message);
        setSpacing(14);
        setPadding(new Insets(18));
        setStyle("-fx-background-color: #faf8ef;");

        setFocusTraversable(true);
        setOnKeyPressed(this::handleKey);

        board.show(game.board());
        updateLabels();
    }

    private void handleKey(KeyEvent event) {

        Direction direction = switch (event.getCode()) {
            case LEFT, A -> Direction.LEFT;
            case RIGHT, D -> Direction.RIGHT;
            case UP, W -> Direction.UP;
            case DOWN, S -> Direction.DOWN;
            default -> null;
        };

        if (direction != null) {
            move(direction);
            event.consume();
        } else if (event.isShortcutDown() && event.getCode() == KeyCode.Z) {
            undo();
        }
    }

    private void move(Direction direction) {

        MoveResult result = game.move(direction);

        if (!result.isChange()) {
            return;
        }

        board.play(result);

        if (game.score() > preferences.getInt("best", 0)) {
            preferences.putInt("best", game.score());
        }

        updateLabels();
    }

    private void undo() {
        if (game.undo()) {
            board.show(game.board());
            updateLabels();
        }
    }

    private void startGame() {
        game = new Game(new Random());
        goalShown = false;
        board.show(game.board());
        updateLabels();
    }

    private void updateLabels() {

        scoreLabel.setText("Score: " + game.score() + "   Best: " + preferences.getInt("best", 0));

        if (game.isOver()) {
            message.setText("Game over! No more moves are possible.");
        } else if (game.hasReachedGoal() && !goalShown) {
            goalShown = true;
            message.setText("You reached " + Game.GOAL + "! You can continue playing.");
        } else {
            message.setText("Use the arrow keys or W A S D. Ctrl+Z takes back a move.");
        }
    }

    public Game game() {
        return game;
    }

    public int visibleTiles() {
        return board.tileCount();
    }
}
