// 142-Coordinator.java
// Author: Furkan Yavuz Genç
// Description: Distributes lines to its workers and collects the results.

package wordcount;

import actor.Actor;
import actor.ActorContext;
import actor.ActorRef;
import actor.Supervision;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class Coordinator implements Actor<Coordinator.Message> {

    sealed interface Message {
    }

    record Line(int number, String text) implements Message {
    }

    record Counted(int number, Map<String, Integer> words) implements Message {
    }

    // No answer came in time.
    record Overdue(int number) implements Message {
    }

    record GetResult(ActorRef<Result> replyTo) implements Message {
    }

    record Result(Map<String, Integer> words, List<Integer> lostLines) {
    }

    private static final int WORKERS = 4;
    private static final Duration PATIENCE = Duration.ofMillis(300);

    private final List<ActorRef<Worker.Work>> workers = new ArrayList<>();
    private final Map<Integer, Line> open = new HashMap<>();
    private final Map<String, Integer> words = new HashMap<>();
    private final List<Integer> lost = new ArrayList<>();
    private ActorRef<Result> replyTo;

    @Override
    public void started(ActorContext<Message> context) {
        for (int i = 1; i <= WORKERS; i++) {
            workers.add(context.spawn("worker-" + i, Worker::new, Supervision.restart(5, Duration.ofSeconds(10))));
        }
    }

    @Override
    public void receive(Message message, ActorContext<Message> context) {
        switch (message) {
            case Line line -> {
                open.put(line.number(), line);
                workers.get(line.number() % WORKERS).tell(new Worker.Work(line, context.self()));
                context.tellLater(PATIENCE, new Overdue(line.number()));
            }
            case Counted(var number, var counted) -> {
                // Not open any more: the answer came too late.
                if (open.remove(number) != null) {
                    counted.forEach((word, count) -> words.merge(word, count, Integer::sum));
                }
            }
            case Overdue(var number) -> {
                if (open.remove(number) != null) {
                    lost.add(number);
                }
            }
            case GetResult(var receiver) -> replyTo = receiver;
        }

        if (replyTo != null && open.isEmpty()) {
            replyTo.tell(new Result(Map.copyOf(words), List.copyOf(lost)));
            replyTo = null;
        }
    }
}
