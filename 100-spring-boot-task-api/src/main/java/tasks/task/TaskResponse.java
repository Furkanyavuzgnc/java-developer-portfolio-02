// 100-TaskResponse.java
// Author: Furkan Yavuz Genç
// Description: The JSON that is sent to the client.

package tasks.task;

import java.time.Instant;
import java.time.LocalDate;

public record TaskResponse(long id, String title, String description, TaskStatus status,
                           Priority priority, LocalDate dueDate, Instant createdAt) {

    static TaskResponse of(Task task) {
        return new TaskResponse(task.getId(), task.getTitle(), task.getDescription(), task.getStatus(),
                task.getPriority(), task.getDueDate(), task.getCreatedAt());
    }
}
