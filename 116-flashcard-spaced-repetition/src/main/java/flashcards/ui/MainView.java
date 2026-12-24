// 116-MainView.java
// Author: Furkan Yavuz Genç
// Description: Switches between the pages of the program.

package flashcards.ui;

import flashcards.model.StudySession;
import flashcards.storage.CardStore;
import javafx.scene.control.Alert;
import javafx.scene.layout.BorderPane;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.function.Supplier;

public final class MainView extends BorderPane {

    // Database methods throw checked exceptions, which Runnable does not allow.
    @FunctionalInterface
    interface DatabaseAction {
        void run() throws SQLException;
    }

    private final CardStore store;
    private final Supplier<LocalDate> calendar;

    public MainView(CardStore store, Supplier<LocalDate> calendar) {
        this.store = store;
        this.calendar = calendar;
        setStyle("-fx-font-size: 14px; -fx-background-color: #f4f5f8;");
        showDecks();
    }

    void showDecks() {
        attempt(() -> setCenter(new DecksPage(this, store.decks(today()))));
    }

    void showCards(String deck) {
        attempt(() -> setCenter(new CardsPage(this, store, deck)));
    }

    void study(String deck) {
        attempt(() -> setCenter(new StudyPage(this, store, deck,
                new StudySession(store.dueCards(deck, today()), today()))));
    }

    LocalDate today() {
        return calendar.get();
    }

    static void attempt(DatabaseAction action) {
        try {
            action.run();
        } catch (SQLException e) {
            new Alert(Alert.AlertType.ERROR, "Database problem: " + e.getMessage()).showAndWait();
        }
    }
}
