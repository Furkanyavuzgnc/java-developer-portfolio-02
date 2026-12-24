// 129-BoardViewModel.java
// Author: Furkan Yavuz Genç
// Description: The state and the logic of the window, without any buttons or
// panes. The view only observes it.

package kanban.viewmodel;

import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import kanban.model.Column;
import kanban.model.Priority;
import kanban.model.Task;
import kanban.storage.BoardStore;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/*
 * MVVM: Model - View - ViewModel
 *
 * The view binds its elements to these lists and properties. When the lists
 * change, the window changes automatically. This class can therefore be tested
 * without opening a window.
 */
public final class BoardViewModel {

    private final Map<Column, ObservableList<Task>> tasks = new EnumMap<>(Column.class);
    private final Map<Column, FilteredList<Task>> visible = new EnumMap<>(Column.class);
    private final StringProperty search = new SimpleStringProperty("");
    private final ReadOnlyStringWrapper message = new ReadOnlyStringWrapper("");
    private final BoardStore store;

    // A move changes two lists, but should be saved only once.
    private boolean saving = true;

    public BoardViewModel(BoardStore store) {

        this.store = store;

        for (Column column : Column.values()) {
            ObservableList<Task> list = FXCollections.observableArrayList();
            FilteredList<Task> filtered = new FilteredList<>(list);
            filtered.predicateProperty().bind(Bindings.createObjectBinding(() -> this::matchesSearch, search));
            tasks.put(column, list);
            visible.put(column, filtered);
        }

        load();
        tasks.values().forEach(list -> list.addListener((ListChangeListener<Task>) _ -> save()));
    }

    private void load() {

        if (!store.exists()) {
            tasks.get(Column.TODO).addAll(
                    Task.create("Drag me to another column", "", Priority.NORMAL),
                    Task.create("Double click to edit", "Every change is saved immediately.", Priority.LOW));
            tasks.get(Column.DONE).add(Task.create("Start the program", "", Priority.HIGH));
            return;
        }

        try {
            store.load().forEach((column, list) -> tasks.get(column).setAll(list));
        } catch (IOException e) {
            // Never save an empty board over a file that could be repaired.
            saving = false;
            message.set("The board could not be loaded and will not be saved: " + e.getMessage());
        }
    }

    private void save() {

        if (!saving) {
            return;
        }

        try {
            store.save(tasks);
            message.set("");
        } catch (IOException e) {
            message.set("The board could not be saved: " + e.getMessage());
        }
    }

    private boolean matchesSearch(Task task) {
        String text = search.get().strip().toLowerCase(Locale.ROOT);
        return task.title().toLowerCase(Locale.ROOT).contains(text)
                || task.description().toLowerCase(Locale.ROOT).contains(text);
    }

    public void add(Column column, Task task) {
        tasks.get(column).add(task);
    }

    public void replace(Task task) {
        for (ObservableList<Task> list : tasks.values()) {
            list.replaceAll(item -> item.id().equals(task.id()) ? task : item);
        }
    }

    public void remove(UUID id) {
        tasks.values().forEach(list -> list.removeIf(task -> task.id().equals(id)));
    }

    // "before" is the task that will follow the moved one. Null means the end.
    // An index would be wrong while a search hides some tasks.
    public void move(UUID id, Column target, UUID before) {

        if (id.equals(before)) {
            return;
        }

        Task task = tasks.values().stream().flatMap(ObservableList::stream)
                .filter(item -> item.id().equals(id)).findFirst().orElse(null);

        // Something from another program was dropped.
        if (task == null) {
            return;
        }

        boolean previous = saving;
        saving = false;
        remove(id);
        saving = previous;

        ObservableList<Task> list = tasks.get(target);
        int index = list.size();

        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id().equals(before)) {
                index = i;
            }
        }

        list.add(index, task);
    }

    // Only the tasks that match the search.
    public ObservableList<Task> tasks(Column column) {
        return visible.get(column);
    }

    // "In Progress (2)" or "In Progress (1 of 2)" during a search
    public StringBinding title(Column column) {

        ObservableList<Task> all = tasks.get(column);
        ObservableList<Task> found = visible.get(column);

        return Bindings.createStringBinding(() -> column.title() + " (" + (found.size() == all.size() ? ""
                : found.size() + " of ") + all.size() + ")", new Observable[]{all, found});
    }

    public StringProperty searchProperty() {
        return search;
    }

    public ReadOnlyStringProperty messageProperty() {
        return message.getReadOnlyProperty();
    }
}
