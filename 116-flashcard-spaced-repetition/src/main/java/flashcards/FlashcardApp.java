// 116-FlashcardApp.java
// Author: Furkan Yavuz Genç
// Description: Opens the database and shows the window.

package flashcards;

import flashcards.storage.CardStore;
import flashcards.ui.MainView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;

public class FlashcardApp extends Application {

    private CardStore store;

    @Override
    public void start(Stage stage) {

        Path file = Path.of(System.getProperty("cards", "flashcards.db"));
        boolean firstStart = Files.notExists(file);

        try {
            store = new CardStore(file);
            if (firstStart) {
                store.addExamples(LocalDate.now());
            }
        } catch (SQLException e) {
            new Alert(Alert.AlertType.ERROR, "The database cannot be opened: " + e.getMessage()).showAndWait();
            return;
        }

        stage.setTitle("116 - Flashcards");
        stage.setScene(new Scene(new MainView(store, LocalDate::now), 760, 520));
        stage.show();
    }

    @Override
    public void stop() throws SQLException {
        if (store != null) {
            store.close();
        }
    }
}
