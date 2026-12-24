// 129-Task.java
// Author: Furkan Yavuz Genç
// Description: A task. It never changes; an edited task is a new object with
// the same id.

package kanban.model;

import java.util.UUID;

public record Task(UUID id, String title, String description, Priority priority) {

    public static final int MAX_TITLE = 80;

    public Task {
        title = title.strip();
        description = description.strip();
        if (title.isEmpty() || title.length() > MAX_TITLE) {
            throw new IllegalArgumentException("The title must have 1 to " + MAX_TITLE + " characters.");
        }
    }

    public static Task create(String title, String description, Priority priority) {
        return new Task(UUID.randomUUID(), title, description, priority);
    }

    public Task with(String newTitle, String newDescription, Priority newPriority) {
        return new Task(id, newTitle, newDescription, newPriority);
    }
}
