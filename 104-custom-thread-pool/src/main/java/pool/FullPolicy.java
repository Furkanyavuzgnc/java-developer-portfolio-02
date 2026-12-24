// 104-FullPolicy.java
// Author: Furkan Yavuz Genç
// Description: What happens to a new task when the queue is full.

package pool;

public enum FullPolicy {

    // The caller waits until there is space.
    BLOCK,

    // The caller gets an exception.
    REJECT,

    // The caller executes the task itself and is therefore slowed down.
    CALLER_RUNS
}
