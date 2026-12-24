// 108-Schedulers.java
// Author: Furkan Yavuz Genç
// Description: The scheduling strategies.

package scheduling;

import java.util.Comparator;
import java.util.List;
import java.util.function.ToLongFunction;

public final class Schedulers {

    private Schedulers() {
    }

    // Takes the process with the smallest value. min() keeps the first one of
    // equal processes, so the one that waits longer wins.
    private record ByValue(String name, boolean preemptive, ToLongFunction<ProcessState> value)
            implements Scheduler {

        @Override
        public ProcessState select(List<ProcessState> ready, int now) {
            return ready.stream().min(Comparator.comparingLong(value)).orElseThrow();
        }
    }

    private record RoundRobin(int quantum) implements Scheduler {

        private RoundRobin {
            if (quantum < 1) {
                throw new IllegalArgumentException("The quantum must be at least 1.");
            }
        }

        @Override
        public String name() {
            return "Round Robin (q=" + quantum + ")";
        }

        @Override
        public ProcessState select(List<ProcessState> ready, int now) {
            return ready.getFirst();
        }
    }

    // Waiting makes a process more important. Without this "aging", a process
    // with a low priority could wait forever.
    private record AgingPriority(int step) implements Scheduler {

        @Override
        public String name() {
            return "Priority with aging";
        }

        @Override
        public ProcessState select(List<ProcessState> ready, int now) {
            return ready.stream()
                    .min(Comparator.comparingInt(process ->
                            process.spec().priority() - (now - process.readySince()) / step))
                    .orElseThrow();
        }
    }

    public static Scheduler firstComeFirstServed() {
        return new ByValue("First Come First Served", false, _ -> 0);
    }

    public static Scheduler shortestJobFirst() {
        return new ByValue("Shortest Job First", false, process -> process.spec().burst());
    }

    public static Scheduler shortestRemainingTime() {
        return new ByValue("Shortest Remaining Time", true, ProcessState::remaining);
    }

    public static Scheduler priority() {
        return new ByValue("Priority (preemptive)", true, process -> process.spec().priority());
    }

    public static Scheduler priorityWithAging() {
        return new AgingPriority(5);
    }

    public static Scheduler roundRobin(int quantum) {
        return new RoundRobin(quantum);
    }

    public static List<Scheduler> all(int quantum) {
        return List.of(firstComeFirstServed(), shortestJobFirst(), shortestRemainingTime(),
                roundRobin(quantum), priority(), priorityWithAging());
    }
}
