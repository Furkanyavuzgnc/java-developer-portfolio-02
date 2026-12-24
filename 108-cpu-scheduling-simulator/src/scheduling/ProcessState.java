// 108-ProcessState.java
// Author: Furkan Yavuz Genç
// Description: The changing state of a process during one simulation.

package scheduling;

public final class ProcessState {

    private final ProcessSpec spec;
    private int remaining;
    private int firstStart = -1;
    private int finish = -1;

    // The moment when the process entered the ready queue the last time.
    private int readySince;

    ProcessState(ProcessSpec spec) {
        this.spec = spec;
        this.remaining = spec.burst();
        this.readySince = spec.arrival();
    }

    public ProcessSpec spec() {
        return spec;
    }

    public int remaining() {
        return remaining;
    }

    public int readySince() {
        return readySince;
    }

    public int finish() {
        return finish;
    }

    // From the arrival to the end.
    public int turnaround() {
        return finish - spec.arrival();
    }

    // The time in the ready queue.
    public int waiting() {
        return turnaround() - spec.burst();
    }

    // How long a user waits for the first reaction.
    public int response() {
        return firstStart - spec.arrival();
    }

    void run(int start, int duration) {
        if (firstStart < 0) {
            firstStart = start;
        }
        remaining -= duration;
        if (remaining == 0) {
            finish = start + duration;
        }
    }

    void backToReady(int now) {
        readySince = now;
    }
}
