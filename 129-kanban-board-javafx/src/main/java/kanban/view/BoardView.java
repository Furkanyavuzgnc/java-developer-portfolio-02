// 129-BoardView.java
// Author: Furkan Yavuz Genç
// Description: The complete window content.

package kanban.view;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import kanban.model.Column;
import kanban.viewmodel.BoardViewModel;

public final class BoardView extends BorderPane {

    public BoardView(BoardViewModel board) {

        setPadding(new Insets(16));
        setStyle("-fx-font-size: 13px;");

        TextField search = new TextField();
        search.setPromptText("Search tasks");
        search.setMaxWidth(260);
        search.textProperty().bindBidirectional(board.searchProperty());
        setTop(search);

        HBox columns = new HBox(14);
        for (Column column : Column.values()) {
            ColumnView view = new ColumnView(board, column);
            // All columns get the same width, no matter what they contain.
            view.setPrefWidth(300);
            HBox.setHgrow(view, Priority.ALWAYS);
            columns.getChildren().add(view);
        }
        BorderPane.setMargin(columns, new Insets(14, 0, 8, 0));
        setCenter(columns);

        Label message = new Label();
        message.textProperty().bind(board.messageProperty());
        message.setStyle("-fx-text-fill: #d1495b;");
        setBottom(message);
    }
}
