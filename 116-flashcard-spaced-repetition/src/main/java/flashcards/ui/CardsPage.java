// 116-CardsPage.java
// Author: Furkan Yavuz Genç
// Description: Shows the cards of a deck in a table and adds new ones.

package flashcards.ui;

import flashcards.model.Card;
import flashcards.storage.CardStore;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

import java.sql.SQLException;
import java.util.function.Function;

final class CardsPage extends BorderPane {

    CardsPage(MainView main, CardStore store, String deck) throws SQLException {

        setPadding(new Insets(24));

        Label title = new Label(deck);
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        setTop(title);

        TableView<Card> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("This deck is empty."));
        table.getColumns().add(column("Question", 280, Card::front));
        table.getColumns().add(column("Answer", 220, Card::back));
        table.getColumns().add(column("Next review", 100, card -> card.schedule().due().toString()));
        table.getItems().addAll(store.cards(deck));
        BorderPane.setMargin(table, new Insets(16, 0, 16, 0));
        setCenter(table);

        TextField front = new TextField();
        front.setPromptText("Question");
        TextField back = new TextField();
        back.setPromptText("Answer");
        HBox.setHgrow(front, Priority.ALWAYS);
        HBox.setHgrow(back, Priority.ALWAYS);

        Button add = new Button("Add card");
        add.disableProperty().bind(front.textProperty().map(String::isBlank)
                .flatMap(empty -> back.textProperty().map(text -> empty || text.isBlank())));
        add.setOnAction(_ -> MainView.attempt(() -> {
            table.getItems().add(store.add(deck, front.getText().strip(), back.getText().strip(), main.today()));
            front.clear();
            back.clear();
            front.requestFocus();
        }));
        back.setOnAction(_ -> add.fire());

        Button delete = new Button("Delete selected");
        delete.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        delete.setOnAction(_ -> MainView.attempt(() -> {
            Card card = table.getSelectionModel().getSelectedItem();
            store.delete(card.id());
            table.getItems().remove(card);
        }));

        Button done = new Button("Back");
        done.setOnAction(_ -> main.showDecks());
        setBottom(new HBox(10, front, back, add, delete, done));
    }

    private static TableColumn<Card, String> column(String title, double width, Function<Card, String> value) {
        TableColumn<Card, String> column = new TableColumn<>(title);
        column.setCellValueFactory(row -> new ReadOnlyStringWrapper(value.apply(row.getValue())));
        column.setPrefWidth(width);
        return column;
    }
}
