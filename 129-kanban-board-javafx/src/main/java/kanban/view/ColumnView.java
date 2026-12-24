// 129-ColumnView.java
// Author: Furkan Yavuz Genç
// Description: One column of the board.

package kanban.view;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import kanban.model.Column;
import kanban.model.Task;
import kanban.viewmodel.BoardViewModel;

final class ColumnView extends VBox {

    ColumnView(BoardViewModel board, Column column) {

        setSpacing(8);
        setPadding(new Insets(12));
        setStyle("-fx-background-color: #e6e9f0; -fx-background-radius: 8;");

        Label title = new Label();
        title.textProperty().bind(board.title(column));
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        ListView<Task> list = new ListView<>(board.tasks(column));
        list.setCellFactory(_ -> new TaskCell(board, column));
        list.setPlaceholder(new Label("Drop a task here"));
        list.setStyle("-fx-background-color: transparent; -fx-control-inner-background: #e6e9f0;"
                + "-fx-background-insets: 0;");
        VBox.setVgrow(list, Priority.ALWAYS);

        // For an empty column, there is no cell that could receive the task.
        list.setOnDragOver(TaskCell::acceptTask);
        list.setOnDragDropped(event -> TaskCell.drop(event, board, column, null));

        list.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                edit(board, list.getSelectionModel().getSelectedItem());
            }
        });
        list.setOnKeyPressed(event -> {
            Task task = list.getSelectionModel().getSelectedItem();
            if (event.getCode() == KeyCode.ENTER) {
                edit(board, task);
            } else if (event.getCode() == KeyCode.DELETE && task != null) {
                board.remove(task.id());
            }
        });

        MenuItem edit = new MenuItem("Edit");
        edit.setOnAction(_ -> edit(board, list.getSelectionModel().getSelectedItem()));
        MenuItem delete = new MenuItem("Delete");
        delete.setOnAction(_ -> {
            Task task = list.getSelectionModel().getSelectedItem();
            if (task != null) {
                board.remove(task.id());
            }
        });
        list.setContextMenu(new ContextMenu(edit, delete));

        Button add = new Button("+ Add task");
        add.setMaxWidth(Double.MAX_VALUE);
        add.setOnAction(_ -> new TaskDialog(null).showAndWait().ifPresent(task -> board.add(column, task)));

        getChildren().addAll(title, list, add);
    }

    private static void edit(BoardViewModel board, Task task) {
        if (task != null) {
            new TaskDialog(task).showAndWait().ifPresent(board::replace);
        }
    }
}
