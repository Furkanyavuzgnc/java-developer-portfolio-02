// 142-ActorSystemTest.java
// Author: Furkan Yavuz Genç
// Description: Tests messages, failures and the life cycle.

package actor;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(30)
class ActorSystemTest {

    private static final Duration SECOND = Duration.ofSeconds(1);
    private static final Supervision RESTART = Supervision.restart(3, Duration.ofMinutes(1));

    private final ActorSystem system = new ActorSystem(4);
    private final BlockingQueue<String> events = new LinkedBlockingQueue<>();
    private final List<DeadLetter> deadLetters = new CopyOnWriteArrayList<>();

    ActorSystemTest() {
        system.onFailure((path, error) -> events.add("failure " + path + " " + error.getMessage()));
        system.onDeadLetter(deadLetters::add);
    }

    @AfterEach
    void close() {
        system.close();
    }

    private void expect(String... expected) throws InterruptedException {
        for (String event : expected) {
            assertEquals(event, events.poll(5, TimeUnit.SECONDS));
        }
        assertNull(events.poll(30, TimeUnit.MILLISECONDS));
    }

    sealed interface Command {
    }

    record Add(int value) implements Command {
    }

    record Get(ActorRef<Integer> replyTo) implements Command {
    }

    record Crash(String text) implements Command {
    }

    record Stop() implements Command {
    }

    private final class Counter implements Actor<Command> {

        private int sum;

        @Override
        public void started(ActorContext<Command> context) {
            events.add("started");
        }

        @Override
        public void receive(Command command, ActorContext<Command> context) {
            switch (command) {
                case Add(var value) -> sum += value;
                case Get(var replyTo) -> replyTo.tell(sum);
                case Crash(var text) -> throw new IllegalStateException(text);
                case Stop() -> context.stopSelf();
            }
        }

        @Override
        public void stopped() {
            events.add("stopped");
        }
    }

    private static int value(ActorRef<Command> counter) {
        return counter.<Integer>ask(Get::new, SECOND).join();
    }

    // The counter uses no lock and no atomic variable.
    @RepeatedTest(10)
    void onlyOneThreadWorksForAnActor() throws Exception {
        ActorRef<Command> counter = system.spawn("counter", Counter::new, RESTART);
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            threads.add(Thread.ofPlatform().start(() -> {
                for (int k = 0; k < 20_000; k++) {
                    counter.tell(new Add(1));
                }
            }));
        }
        for (Thread thread : threads) {
            thread.join();
        }
        assertEquals(160_000, value(counter));
    }

    @Test
    void messagesOfOneSenderKeepTheirOrder() {
        List<Integer> received = new ArrayList<>();
        ActorRef<Object> actor = system.spawn("order", () -> (message, _) -> {
            if (message instanceof CountDownLatch latch) {
                latch.countDown();
            } else {
                received.add((Integer) message);
            }
        }, RESTART);
        List<Integer> expected = new ArrayList<>();
        for (int i = 0; i < 100_000; i++) {
            expected.add(i);
            actor.tell(i);
        }
        CountDownLatch latch = new CountDownLatch(1);
        actor.tell(latch);
        assertTrue(assertDoesNotTimeOut(latch));
        assertEquals(expected, received);
    }

    private static boolean assertDoesNotTimeOut(CountDownLatch latch) {
        try {
            return latch.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            return false;
        }
    }

    @Test
    void restartLosesTheDataButKeepsTheMailbox() throws Exception {
        ActorRef<Command> counter = system.spawn("counter", Counter::new, RESTART);
        counter.tell(new Add(5));
        counter.tell(new Crash("oops"));
        counter.tell(new Add(2));
        assertEquals(2, value(counter));
        expect("started", "failure /user/counter oops", "stopped", "started");
    }

    @Test
    void resumeKeepsTheData() throws Exception {
        ActorRef<Command> counter = system.spawn("counter", Counter::new, Supervision.RESUME);
        counter.tell(new Add(5));
        counter.tell(new Crash("oops"));
        counter.tell(new Add(2));
        assertEquals(7, value(counter));
        expect("started", "failure /user/counter oops");
    }

    @Test
    void stopsAfterTooManyRestarts() throws Exception {
        ActorRef<Command> counter = system.spawn("counter", Counter::new, RESTART);
        for (int i = 1; i <= 4; i++) {
            counter.tell(new Crash("" + i));
        }
        counter.tell(new Add(1));
        expect("started", "failure /user/counter 1", "stopped", "started", "failure /user/counter 2", "stopped",
                "started", "failure /user/counter 3", "stopped", "started", "failure /user/counter 4", "stopped");
        assertEquals(List.of(new DeadLetter(new Add(1), "/user/counter")), deadLetters);
    }

    @Test
    void differentErrorsCanHaveDifferentDecisions() {
        ActorRef<Command> counter = system.spawn("counter", Counter::new, Supervision.of(error ->
                error.getMessage().equals("small") ? Supervision.Decision.RESUME : Supervision.Decision.STOP));
        counter.tell(new Add(1));
        counter.tell(new Crash("small"));
        assertEquals(1, value(counter));
        counter.tell(new Crash("large"));
        CompletionException error = assertThrows(CompletionException.class,
                () -> counter.<Integer>ask(Get::new, Duration.ofMillis(100)).join());
        assertInstanceOf(TimeoutException.class, error.getCause());
    }

    // The parent creates two children. The message "crash" goes to the first.
    private Actor<String> parent(Supervision childSupervision) {
        return new Actor<>() {

            private ActorRef<Command> child;

            @Override
            public void started(ActorContext<String> context) {
                events.add("parent started");
                child = context.spawn("child", Counter::new, childSupervision);
            }

            @Override
            public void receive(String message, ActorContext<String> context) {
                switch (message) {
                    case "crash" -> child.tell(new Crash("oops"));
                    case "crash parent" -> throw new IllegalStateException("bad parent");
                    case "stop child" -> {
                        context.watch(child, "child is gone");
                        context.stop(child);
                    }
                    case "same name" -> context.spawn("child", Counter::new, RESTART);
                    default -> events.add(message);
                }
            }

            @Override
            public void stopped() {
                events.add("parent stopped");
            }
        };
    }

    @Test
    void escalatedFailuresRestartTheParent() throws Exception {
        ActorRef<String> parent = system.spawn("parent", () -> parent(Supervision.ESCALATE), RESTART);
        parent.tell("crash");
        expect("parent started", "started", "failure /user/parent/child oops", "failure /user/parent oops", "stopped",
                "parent stopped", "parent started", "started");
    }

    @Test
    void escalatedFailuresStopTheChildIfTheParentResumes() throws Exception {
        ActorRef<String> parent = system.spawn("parent", () -> parent(Supervision.ESCALATE), Supervision.RESUME);
        parent.tell("crash");
        expect("parent started", "started", "failure /user/parent/child oops", "failure /user/parent oops", "stopped");
        parent.tell("still here");
        expect("still here");
    }

    @Test
    void restartingAParentReplacesItsChildren() throws Exception {
        ActorRef<String> parent = system.spawn("parent", () -> parent(RESTART), RESTART);
        expect("parent started", "started");
        parent.tell("crash parent");
        parent.tell("hello");
        expect2("failure /user/parent bad parent", "stopped", "parent stopped", "parent started");
        // The new child starts at the same time as the parent goes on.
        List<String> rest = new ArrayList<>(List.of(events.take(), events.take()));
        rest.sort(null);
        assertEquals(List.of("hello", "started"), rest);
    }

    private void expect2(String... expected) throws InterruptedException {
        for (String event : expected) {
            assertEquals(event, events.poll(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void watchersAreInformedAndNamesCanBeUsedAgain() throws Exception {
        ActorRef<String> parent = system.spawn("parent", () -> parent(RESTART), Supervision.RESUME);
        parent.tell("same name");
        expect("parent started", "started",
                "failure /user/parent /user/parent already has a child with the name child.");
        parent.tell("stop child");
        expect("stopped", "child is gone");
        parent.tell("same name");
        expect("started");
        assertThrows(IllegalArgumentException.class, () -> system.spawn("parent", Counter::new, RESTART));
        assertThrows(IllegalArgumentException.class, () -> system.spawn("a/b", Counter::new, RESTART));
    }

    @Test
    void childrenStopBeforeTheirParent() throws Exception {
        system.spawn("parent", () -> parent(RESTART), RESTART);
        expect("parent started", "started");
        system.close();
        expect("stopped", "parent stopped");
        assertThrows(IllegalStateException.class, () -> system.spawn("late", Counter::new, RESTART));
    }

    @Test
    void messagesForStoppedActorsAreDeadLetters() throws Exception {
        ActorRef<Command> counter = system.spawn("counter", Counter::new, RESTART);
        counter.tell(new Stop());
        counter.tell(new Add(1));
        expect("started", "stopped");
        counter.tell(new Add(2));
        system.close();
        counter.tell(new Add(3));
        assertEquals(List.of(new Add(1), new Add(2), new Add(3)),
                deadLetters.stream().map(DeadLetter::message).toList());
    }

    @Test
    void brokenConstructorsAreAlsoSupervised() throws Exception {
        AtomicInteger attempts = new AtomicInteger();
        ActorRef<Command> counter = system.spawn("counter", () -> {
            if (attempts.incrementAndGet() < 3) {
                throw new IllegalStateException("attempt " + attempts);
            }
            return new Counter();
        }, RESTART);
        assertEquals(0, value(counter));
        expect("failure /user/counter attempt 1", "failure /user/counter attempt 2", "started");
    }

    @Test
    void delayedMessagesArriveLater() throws Exception {
        long start = System.nanoTime();
        ActorRef<String> actor = system.spawn("timer", () -> (message, context) -> {
            events.add(message);
            if (message.equals("go")) {
                context.tellLater(Duration.ofMillis(100), "later");
            }
        }, RESTART);
        actor.tell("go");
        assertEquals("go", events.take());
        assertEquals("later", events.take());
        assertTrue(System.nanoTime() - start >= 100_000_000);
    }

    // A chain of actors: each one passes the number to the next one.
    @Test
    void manyActorsNeedFewThreads() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger result = new AtomicInteger();
        ActorRef<Integer> next = system.spawn("last", () -> (number, _) -> {
            result.set(number);
            latch.countDown();
        }, RESTART);
        for (int i = 0; i < 50_000; i++) {
            ActorRef<Integer> target = next;
            next = system.spawn("actor-" + i, () -> (number, _) -> target.tell(number + 1), RESTART);
        }
        next.tell(0);
        assertTrue(latch.await(20, TimeUnit.SECONDS));
        assertEquals(50_000, result.get());
    }
}
