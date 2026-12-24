// 100-InvalidStatusChangeException.java
// Author: Furkan Yavuz Genç
// Description: Is thrown for a forbidden status change. The error handler
// converts it to status 409.

package tasks.task;

public class InvalidStatusChangeException extends RuntimeException {

    public InvalidStatusChangeException(TaskStatus from, TaskStatus to) {
        super("A task cannot change from " + from + " to " + to + ".");
    }
}
