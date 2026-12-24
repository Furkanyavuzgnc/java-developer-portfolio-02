// 100-TaskRequest.java
// Author: Furkan Yavuz Genç
// Description: The JSON that a client sends to create or change a task. The
// annotations describe the validation.

package tasks.task;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TaskRequest(
        @NotBlank @Size(max = 100) String title,
        @Size(max = 1000) String description,
        Priority priority,
        @FutureOrPresent LocalDate dueDate) {

    // The priority is optional.
    public TaskRequest {
        if (priority == null) {
            priority = Priority.NORMAL;
        }
    }
}
