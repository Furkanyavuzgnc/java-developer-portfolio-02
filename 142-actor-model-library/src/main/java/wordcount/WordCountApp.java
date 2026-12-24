// 142-WordCountApp.java
// Author: Furkan Yavuz Genç
// Description: Counts words with several workers and measures the speed of
// messages.

package wordcount;

import actor.Actor;
import actor.ActorContext;
import actor.ActorRef;
import actor.ActorSystem;
import actor.Supervision;

import java.time.Duration;
import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class WordCountApp {

    private static final String TEXT = """
            The actor model was described in 1973.
            An actor has a mailbox and handles one message after another.
            This line is dam\uFFFDged and crashes a worker.
            The worker is replaced by a new one and the other actors do not notice it.
            An actor never touches the data of another actor.
            """;

    // Sends a number back and forth until it reaches zero.
    private record Ball(int remaining, ActorRef<Ball> other) {
    }

    private static final class Player implements Actor<Ball> {

        private final CompletableFuture<Void> finished;

        private Player(CompletableFuture<Void> finished) {
            this.finished = finished;
        }

        @Override
        public void receive(Ball ball, ActorContext<Ball> context) {
            if (ball.remaining() == 0) {
                finished.complete(null);
            } else {
                ball.other().tell(new Ball(ball.remaining() - 1, context.self()));
            }
        }
    }

    public static void main(String[] args) {

        System.out.println("===== ACTOR MODEL =====");

        try (ActorSystem system = new ActorSystem()) {
            system.onFailure((path, error) -> System.out.println("  " + path + " failed: " + error.getMessage()));
            countWords(system);
            playPingPong(system);
        }
    }

    private static void countWords(ActorSystem system) {

        System.out.println("\nCounting words with 4 workers:");
        ActorRef<Coordinator.Message> coordinator = system.spawn("coordinator", Coordinator::new, Supervision.STOP);

        int number = 1;
        for (String line : TEXT.lines().toList()) {
            coordinator.tell(new Coordinator.Line(number++, line));
        }

        Coordinator.Result result = coordinator
                .<Coordinator.Result>ask(Coordinator.GetResult::new, Duration.ofSeconds(5)).join();

        result.words().entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(5)
                .forEach(entry -> System.out.println("  " + entry.getKey() + ": " + entry.getValue()));
        System.out.println("  Lines without a result: " + result.lostLines());
    }

    private static void playPingPong(ActorSystem system) {

        int messages = 1_000_000;
        CompletableFuture<Void> finished = new CompletableFuture<>();
        ActorRef<Ball> ann = system.spawn("ann", () -> new Player(finished), Supervision.STOP);
        ActorRef<Ball> bob = system.spawn("bob", () -> new Player(finished), Supervision.STOP);

        long start = System.nanoTime();
        ann.tell(new Ball(messages, bob));
        finished.join();
        System.out.println("\nPing-pong with " + messages + " messages: " + (System.nanoTime() - start) / 1_000_000
                + " ms");
    }
}
