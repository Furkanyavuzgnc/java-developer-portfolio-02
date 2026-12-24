// 129-BoardViewModelTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the logic without a window. This is the advantage of
// MVVM.

package kanban;

import javafx.beans.binding.StringBinding;
import kanban.model.Column;
import kanban.model.Priority;
import kanban.model.Task;
import kanban.storage.BoardStore;
import kanban.viewmodel.BoardViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardViewModelTest {

    @TempDir
    private Path folder;

    private Path file;
    private BoardViewModel board;
    private final Task a = Task.create("a", "", Priority.LOW);
    private final Task b = Task.create("b", "", Priority.NORMAL);
    private final Task c = Task.create("c", "with b", Priority.HIGH);

    @BeforeEach
    void createBoard() throws IOException {
        file = folder.resolve("board.txt");
        Files.createFile(file);
        board = open();
        board.add(Column.TODO, a);
        board.add(Column.TODO, b);
        board.add(Column.TODO, c);
    }

    private BoardViewModel open() {
        return new BoardViewModel(new BoardStore(file));
    }

    @Test
    void movesTasksToTheCorrectPlace() {

        board.move(c.id(), Column.TODO, a.id());
        assertEquals(List.of(c, a, b), board.tasks(Column.TODO));

        board.move(a.id(), Column.DOING, null);
        board.move(b.id(), Column.DOING, a.id());
        assertEquals(List.of(b, a), board.tasks(Column.DOING));

        board.move(b.id(), Column.DOING, b.id());
        board.move(UUID.randomUUID(), Column.DONE, null);
        assertEquals(List.of(b, a), board.tasks(Column.DOING));
        assertEquals(List.of(), board.tasks(Column.DONE));
    }

    @Test
    void searchHidesTasksButKeepsTheirOrder() {

        StringBinding title = board.title(Column.TODO);
        assertEquals("To Do (3)", title.get());

        board.searchProperty().set(" B ");
        assertEquals(List.of(b, c), board.tasks(Column.TODO));
        assertEquals("To Do (2 of 3)", title.get());

        // Between the hidden a and the visible b
        board.move(c.id(), Column.TODO, b.id());
        board.searchProperty().set("");
        assertEquals(List.of(a, c, b), board.tasks(Column.TODO));
    }

    @Test
    void everyChangeIsSaved() {

        Task edited = b.with("Line\\n1", "tab\there\nand \"a\\b\" ü", Priority.HIGH);
        board.replace(edited);
        board.move(a.id(), Column.DONE, null);
        board.remove(c.id());

        BoardViewModel loaded = open();
        assertEquals(List.of(edited), loaded.tasks(Column.TODO));
        assertEquals(List.of(a), loaded.tasks(Column.DONE));
        assertEquals("", loaded.messageProperty().get());
    }

    @Test
    void aDamagedFileIsNeverOverwritten() throws IOException {

        Files.writeString(file, "TODO\tnonsense\n");
        BoardViewModel damaged = open();
        assertTrue(damaged.messageProperty().get().contains("Line 1"));

        damaged.add(Column.TODO, a);
        assertEquals("TODO\tnonsense\n", Files.readString(file));
    }

    @Test
    void titlesAreRequired() {
        assertThrows(IllegalArgumentException.class, () -> Task.create("  ", "", Priority.LOW));
    }
}
