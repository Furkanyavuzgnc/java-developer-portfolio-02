// 129-TaskCell.java
// Author: Furkan Yavuz Genç
// Description: Shows a task as a card and supports drag and drop.

package kanban.view;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.VBox;
import kanban.model.Column;
import kanban.model.Task;
import kanban.viewmodel.BoardViewModel;

import java.util.UUID;

final class TaskCell extends ListCell<Task> {

    private static final String EMPTY = "-fx-background-color: transparent; -fx-padding: 0;";

    private final Label title = new Label();
    private final Label description = new Label();
    private final VBox card = new VBox(4, title, description);

    TaskCell(BoardViewModel board, Column column) {

        title.setWrapText(true);
        title.setStyle("-fx-font-weight: bold; -fx-text-fill: #223;");
        description.setWrapText(true);
        description.setStyle("-fx-text-fill: #667;");
        card.setPadding(new Insets(10));

        // Without this width, long texts would create a horizontal scroll bar.
        setPrefWidth(0);

        setOnDragDetected(event -> {
            if (getItem() != null) {
                Dragboard dragboard = startDragAndDrop(TransferMode.MOVE);
                ClipboardContent content = new ClipboardContent();
                content.putString(getItem().id().toString());
                dragboard.setContent(content);
                dragboard.setDragView(card.snapshot(null, null));
                event.consume();
            }
        });

        setOnDragOver(TaskCell::acceptTask);
        setOnDragEntered(_ -> {
            if (getItem() != null) {
                setStyle(EMPTY + "-fx-border-color: #3f7cac transparent transparent transparent;"
                        + "-fx-border-width: 3 0 0 0;");
            }
        });
        setOnDragExited(_ -> setStyle(EMPTY));
        setOnDragDropped(event -> drop(event, board, column, getItem() == null ? null : getItem().id()));
    }

    static void acceptTask(DragEvent event) {
        if (event.getDragboard().hasString()) {
            event.acceptTransferModes(TransferMode.MOVE);
        }
        event.consume();
    }

    static void drop(DragEvent event, BoardViewModel board, Column column, UUID before) {

        boolean successful = false;

        try {
            board.move(UUID.fromString(event.getDragboard().getString()), column, before);
            successful = true;
        } catch (IllegalArgumentException e) {
            // This text is not a task, it comes from another program.
        }

        event.setDropCompleted(successful);
        event.consume();
    }

    // Cells are used again for other tasks, so everything must be set.
    @Override
    protected void updateItem(Task task, boolean empty) {

        super.updateItem(task, empty);
        setStyle(EMPTY);

        if (empty || task == null) {
            setGraphic(null);
            return;
        }

        title.setText(task.title());
        description.setText(task.description());
        description.setVisible(!task.description().isEmpty());
        description.setManaged(!task.description().isEmpty());
        card.setStyle("-fx-background-color: white; -fx-background-radius: 6; -fx-border-radius: 6;"
                + "-fx-border-width: 0 0 0 5; -fx-border-color: " + task.priority().color() + ";");
        VBox holder = new VBox(card);
        holder.setPadding(new Insets(4));
        setGraphic(holder);
    }
}
