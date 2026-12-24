// 100-TaskStatus.java
// Author: Furkan Yavuz Genç
// Description: The states of a task and the allowed changes between them.

package tasks.task;

public enum TaskStatus {

    OPEN, IN_PROGRESS, DONE;

    // A finished task can be opened again, but it cannot go back to "in progress".
    public boolean canChangeTo(TaskStatus next) {
        return switch (this) {
            case OPEN -> next == IN_PROGRESS || next == DONE;
            case IN_PROGRESS -> next == OPEN || next == DONE;
            case DONE -> next == OPEN;
        };
    }
}
