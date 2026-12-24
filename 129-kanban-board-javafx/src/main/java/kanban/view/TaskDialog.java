// 129-TaskDialog.java
// Author: Furkan Yavuz Genç
// Description: A form for a new or an existing task.

package kanban.view;

import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.GridPane;
import kanban.model.Priority;
import kanban.model.Task;

final class TaskDialog extends Dialog<Task> {

    // "task" is null for a new one.
    TaskDialog(Task task) {

        setTitle(task == null ? "New Task" : "Edit Task");

        TextField title = new TextField(task == null ? "" : task.title());
        title.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().length() <= Task.MAX_TITLE ? change : null));

        TextArea description = new TextArea(task == null ? "" : task.description());
        description.setPrefRowCount(4);
        description.setPrefColumnCount(28);
        description.setWrapText(true);

        ComboBox<Priority> priority = new ComboBox<>(FXCollections.observableArrayList(Priority.values()));
        priority.setValue(task == null ? Priority.NORMAL : task.priority());

        GridPane form = new GridPane(10, 10);
        form.addRow(0, new Label("Title"), title);
        form.addRow(1, new Label("Description"), description);
        form.addRow(2, new Label("Priority"), priority);

        getDialogPane().setContent(form);
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Node ok = getDialogPane().lookupButton(ButtonType.OK);
        ok.disableProperty().bind(title.textProperty().map(String::isBlank));
        setOnShown(_ -> title.requestFocus());

        setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return null;
            }
            return task == null ? Task.create(title.getText(), description.getText(), priority.getValue())
                    : task.with(title.getText(), description.getText(), priority.getValue());
        });
    }
}
