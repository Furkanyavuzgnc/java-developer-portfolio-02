// 129-BoardStore.java
// Author: Furkan Yavuz Genç
// Description: Saves the board in a text file with one task per line.

package kanban.storage;

import kanban.model.Column;
import kanban.model.Priority;
import kanban.model.Task;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class BoardStore {

    private final Path file;

    public BoardStore(Path file) {
        this.file = file;
    }

    public boolean exists() {
        return Files.exists(file);
    }

    // First write a new file and then replace the old one. A crash in between
    // cannot destroy the board.
    public void save(Map<Column, ? extends List<Task>> board) throws IOException {

        List<String> lines = new ArrayList<>();

        board.forEach((column, tasks) -> {
            for (Task task : tasks) {
                lines.add(String.join("\t", column.name(), task.id().toString(), task.priority().name(),
                        escape(task.title()), escape(task.description())));
            }
        });

        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(temporary, lines);
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
    }

    public Map<Column, List<Task>> load() throws IOException {

        Map<Column, List<Task>> board = new EnumMap<>(Column.class);

        for (Column column : Column.values()) {
            board.put(column, new ArrayList<>());
        }

        int number = 0;

        for (String line : Files.readAllLines(file)) {

            number++;

            try {
                String[] parts = line.split("\t", -1);
                board.get(Column.valueOf(parts[0])).add(new Task(UUID.fromString(parts[1]),
                        unescape(parts[3]), unescape(parts[4]), Priority.valueOf(parts[2])));
            } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
                throw new IOException("Line " + number + " of " + file + " is damaged.");
            }
        }

        return board;
    }

    // Tabs and line breaks separate the fields, so they must not appear in them.
    private static String escape(String text) {
        return text.replace("\\", "\\\\").replace("\t", "\\t").replace("\r", "").replace("\n", "\\n");
    }

    private static String unescape(String text) {

        StringBuilder result = new StringBuilder();

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' && i + 1 < text.length()) {
                char next = text.charAt(++i);
                result.append(next == 'n' ? '\n' : next == 't' ? '\t' : next);
            } else {
                result.append(c);
            }
        }

        return result.toString();
    }
}
