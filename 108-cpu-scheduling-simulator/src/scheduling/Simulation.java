// 108-Simulation.java
// Author: Furkan Yavuz Genç
// Description: Simulates one CPU with a scheduler and calculates the
// statistics.

package scheduling;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToIntFunction;

public final class Simulation {

    public record Result(String scheduler, List<ProcessState> processes, List<Slice> slices, int contextSwitches) {

        public int totalTime() {
            return slices.getLast().end();
        }

        public double average(ToIntFunction<ProcessState> value) {
            return processes.stream().mapToInt(value).average().orElse(0);
        }

        // The part of the time in which the CPU was working.
        public double utilization() {
            int busy = slices.stream().filter(slice -> slice.name() != null)
                    .mapToInt(slice -> slice.end() - slice.start()).sum();
            return 100.0 * busy / totalTime();
        }
    }

    private Simulation() {
    }

    public static Result run(List<ProcessSpec> specs, Scheduler scheduler) {

        if (specs.isEmpty()) {
            throw new IllegalArgumentException("There are no processes.");
        }

        List<ProcessState> all = specs.stream().map(ProcessState::new).toList();

        // Sorting is stable: processes with the same arrival keep their order.
        List<ProcessState> future = new ArrayList<>(all);
        future.sort(Comparator.comparingInt(process -> process.spec().arrival()));

        List<ProcessState> ready = new ArrayList<>();
        List<Slice> slices = new ArrayList<>();
        int now = 0;

        while (!future.isEmpty() || !ready.isEmpty()) {

            moveArrived(future, ready, now);

            if (ready.isEmpty()) {
                int next = future.getFirst().spec().arrival();
                slices.add(new Slice(null, now, next));
                now = next;
                continue;
            }

            ProcessState process = scheduler.select(ready, now);
            ready.remove(process);

            // Jump directly to the next interesting moment.
            int duration = Math.min(process.remaining(), scheduler.quantum());

            if (scheduler.preemptive() && !future.isEmpty()) {
                duration = Math.min(duration, future.getFirst().spec().arrival() - now);
            }

            process.run(now, duration);
            addSlice(slices, process.spec().name(), now, now + duration);
            now += duration;

            // Processes that arrived meanwhile are in front of the interrupted one.
            moveArrived(future, ready, now);

            if (process.remaining() > 0) {
                process.backToReady(now);
                ready.add(process);
            }
        }

        return new Result(scheduler.name(), all, List.copyOf(slices), countSwitches(slices));
    }

    private static void moveArrived(List<ProcessState> future, List<ProcessState> ready, int now) {
        while (!future.isEmpty() && future.getFirst().spec().arrival() <= now) {
            ready.add(future.removeFirst());
        }
    }

    // Join two bars if the same process simply continues.
    private static void addSlice(List<Slice> slices, String name, int start, int end) {
        if (!slices.isEmpty() && name.equals(slices.getLast().name())) {
            start = slices.removeLast().start();
        }
        slices.add(new Slice(name, start, end));
    }

    // A change from one process to another one, also with a pause between them.
    private static int countSwitches(List<Slice> slices) {
        List<String> names = slices.stream().map(Slice::name).filter(name -> name != null).toList();
        int switches = 0;

        for (int i = 1; i < names.size(); i++) {
            if (!names.get(i).equals(names.get(i - 1))) {
                switches++;
            }
        }

        return switches;
    }
}
