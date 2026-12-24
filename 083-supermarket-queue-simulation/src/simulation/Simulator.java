// 083-Simulator.java
// Author: Furkan Yavuz Genç
// Description: The engine of the discrete event simulation: a clock and a
// queue of future events.

package simulation;

import java.util.PriorityQueue;

public class Simulator {

    private final PriorityQueue<Event> events = new PriorityQueue<>();
    private double now;
    private long created;

    public double now() {
        return now;
    }

    // Plan an action for later. The delay is given in minutes.
    public void schedule(double delay, Runnable action) {

        if (delay < 0) {
            throw new IllegalArgumentException("Events cannot be in the past.");
        }

        events.add(new Event(now + delay, created++, action));
    }

    // The clock does not tick. It moves directly to the next event, so a whole
    // day is simulated in a few milliseconds.
    public void run() {

        while (!events.isEmpty()) {
            Event event = events.poll();
            now = event.time();
            event.action().run();
        }
    }
}
