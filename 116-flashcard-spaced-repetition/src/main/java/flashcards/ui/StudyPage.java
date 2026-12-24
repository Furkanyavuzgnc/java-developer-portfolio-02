// 116-StudyPage.java
// Author: Furkan Yavuz Genç
// Description: Asks the due cards one after another.

package flashcards.ui;

import flashcards.model.Card;
import flashcards.model.Rating;
import flashcards.model.Schedule;
import flashcards.model.StudySession;
import flashcards.storage.CardStore;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

final class StudyPage extends BorderPane {

    private final MainView main;
    private final CardStore store;
    private final String deck;
    private final StudySession session;

    private final Label progress = new Label();
    private final Label front = new Label();
    private final Label back = new Label();
    private final HBox buttons = new HBox(12);
    private boolean answerVisible;

    StudyPage(MainView main, CardStore store, String deck, StudySession session) {

        this.main = main;
        this.store = store;
        this.deck = deck;
        this.session = session;

        setPadding(new Insets(24));

        front.setWrapText(true);
        front.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-alignment: center;");
        back.setWrapText(true);
        back.setStyle("-fx-font-size: 20px; -fx-text-fill: #2a6f97; -fx-text-alignment: center;");

        VBox card = new VBox(30, front, back);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(30));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 12;");
        BorderPane.setMargin(card, new Insets(16, 0, 16, 0));

        Button stop = new Button("Stop");
        stop.setOnAction(_ -> main.showDecks());
        HBox top = new HBox(16, stop, progress);
        top.setAlignment(Pos.CENTER_LEFT);

        buttons.setAlignment(Pos.CENTER);
        setTop(top);
        setCenter(card);
        setBottom(buttons);

        // A filter gets the keys before the focused button does.
        addEventFilter(KeyEvent.KEY_PRESSED, this::handleKey);
        showQuestion();
    }

    private void showQuestion() {

        Card card = session.current();
        answerVisible = false;
        back.setText("");

        if (card == null) {
            progress.setText("");
            front.setText("Well done! No more cards are due today.");
            back.setText(session.reviews() + " answers");
            Button finish = new Button("Back to the decks");
            finish.setOnAction(_ -> main.showDecks());
            setButtons(finish);
            return;
        }

        progress.setText(deck + "   " + session.remaining() + " cards left");
        front.setText(card.front());
        Button show = new Button("Show answer (space)");
        show.setOnAction(_ -> showAnswer());
        setButtons(show);
    }

    private void showAnswer() {

        Card card = session.current();
        answerVisible = true;
        back.setText(card.back());

        Button[] ratings = new Button[Rating.values().length];

        // Every button shows when the card would come again.
        for (Rating rating : Rating.values()) {
            Schedule next = card.schedule().review(rating, main.today());
            Button button = new Button(rating.label() + "\n" + describe(next.intervalDays()));
            button.setStyle("-fx-text-alignment: center;");
            button.setPrefWidth(120);
            button.setOnAction(_ -> rate(rating));
            ratings[rating.ordinal()] = button;
        }

        setButtons(ratings);
    }

    private static String describe(int days) {
        return days == 0 ? "today" : days == 1 ? "tomorrow" : "in " + days + " days";
    }

    // Save after every answer. Nothing is lost if the window is closed.
    private void rate(Rating rating) {
        MainView.attempt(() -> store.saveSchedule(session.rate(rating)));
        showQuestion();
    }

    private void setButtons(Button... newButtons) {
        buttons.getChildren().setAll(newButtons);
        // The page may not be part of the window yet.
        Platform.runLater(newButtons[0]::requestFocus);
    }

    // Space shows the answer, the keys 1 to 4 rate it.
    private void handleKey(KeyEvent event) {

        if (session.current() == null) {
            return;
        }
        if (event.getCode() == KeyCode.SPACE) {
            if (!answerVisible) {
                showAnswer();
            }
            event.consume();
            return;
        }

        int number = "1234".indexOf(event.getText());

        if (answerVisible && event.getText().length() == 1 && number >= 0) {
            rate(Rating.values()[number]);
            event.consume();
        }
    }
}
