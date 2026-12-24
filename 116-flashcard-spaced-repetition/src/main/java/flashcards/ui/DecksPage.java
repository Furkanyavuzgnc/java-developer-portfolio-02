// 116-DecksPage.java
// Author: Furkan Yavuz Genç
// Description: The start page with all decks.

package flashcards.ui;

import flashcards.model.DeckInfo;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

final class DecksPage extends BorderPane {

    DecksPage(MainView main, List<DeckInfo> decks) {

        setPadding(new Insets(24));

        Label title = new Label("My Decks");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        setTop(title);

        VBox list = new VBox(10);
        list.setPadding(new Insets(16, 0, 16, 0));
        decks.forEach(deck -> list.getChildren().add(createRow(main, deck)));

        if (decks.isEmpty()) {
            list.getChildren().add(new Label("There are no cards yet. Create a deck below."));
        }

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: #f4f5f8;");
        setCenter(scroll);

        TextField name = new TextField();
        name.setPromptText("Name of a new deck");
        Button create = new Button("Create deck");
        create.disableProperty().bind(name.textProperty().map(String::isBlank));
        // A deck exists only through its cards, so go directly to the editor.
        create.setOnAction(_ -> main.showCards(name.getText().strip()));
        name.setOnAction(_ -> create.fire());
        setBottom(new HBox(10, name, create));
    }

    private static HBox createRow(MainView main, DeckInfo deck) {

        Label name = new Label(deck.name());
        name.setStyle("-fx-font-size: 17px; -fx-font-weight: bold;");
        Label numbers = new Label(deck.due() + " due, " + deck.cards() + " in total");
        numbers.setStyle("-fx-text-fill: #667;");

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);

        Button edit = new Button("Edit");
        edit.setOnAction(_ -> main.showCards(deck.name()));
        Button study = new Button("Study");
        study.setDisable(deck.due() == 0);
        study.setOnAction(_ -> main.study(deck.name()));

        HBox row = new HBox(12, new VBox(2, name, numbers), space, edit, study);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12));
        row.setStyle("-fx-background-color: white; -fx-background-radius: 8;");
        return row;
    }
}
