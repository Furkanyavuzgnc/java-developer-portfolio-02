// 100-TaskNotFoundException.java
// Author: Furkan Yavuz Genç
// Description: Is thrown when a task does not exist. The error handler
// converts it to status 404.

package tasks.task;

public class TaskNotFoundException extends RuntimeException {

    public TaskNotFoundException(long id) {
        super("There is no task with the id " + id + ".");
    }
}
