// 108-Scheduler.java
// Author: Furkan Yavuz Genç
// Description: A strategy that selects the next process.

package scheduling;

import java.util.List;

public interface Scheduler {

    String name();

    // Selects one process of the ready queue, which is never empty. The queue
    // is ordered by the time when the processes became ready.
    ProcessState select(List<ProcessState> ready, int now);

    // A process is interrupted after this time and goes to the end of the queue.
    default int quantum() {
        return Integer.MAX_VALUE;
    }

    // Should a new process be able to interrupt the running one?
    default boolean preemptive() {
        return false;
    }
}
