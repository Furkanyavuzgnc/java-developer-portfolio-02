// 100-StatusRequest.java
// Author: Furkan Yavuz Genç
// Description: The JSON for changing only the status.

package tasks.task;

import jakarta.validation.constraints.NotNull;

public record StatusRequest(@NotNull TaskStatus status) {
}
