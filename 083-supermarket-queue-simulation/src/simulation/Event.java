// 083-Event.java
// Author: Furkan Yavuz Genç
// Description: Something that happens at a certain time. The simulation
// jumps from event to event.

package simulation;

public record Event(double time, long order, Runnable action) implements Comparable<Event> {

    // Events at the same time run in the order in which they were created.
    @Override
    public int compareTo(Event other) {

        int byTime = Double.compare(time, other.time);
        return byTime != 0 ? byTime : Long.compare(order, other.order);
    }
}
