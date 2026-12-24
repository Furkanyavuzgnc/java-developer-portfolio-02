// 142-ActorSystem.java
// Author: Furkan Yavuz Genç
// Description: Owns the threads and the first actors.

package actor;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/*
 * Millions of actors can share a few threads, because an actor without messages
 * only needs some memory. In return, an actor must not block its thread.
 */
public final class ActorSystem implements AutoCloseable {

    private record Spawn(Runnable action) {
    }

    private final ExecutorService threads;
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor(
            Thread.ofPlatform().daemon().name("actor-timer").factory());
    private final CountDownLatch stopped = new CountDownLatch(1);
    private volatile Consumer<DeadLetter> deadLetters = _ -> {
    };
    private volatile BiConsumer<String, Throwable> failures = (path, error) ->
            System.err.println("Actor " + path + " failed: " + error);

    // The parent of all actors that are created from outside
    private final ActorCell<Spawn> guardian;

    // The context of the guardian. It is only used inside of its messages.
    private volatile ActorContext<Spawn> guardianContext;

    public ActorSystem() {
        this(Runtime.getRuntime().availableProcessors());
    }

    public ActorSystem(int threadCount) {
        threads = Executors.newFixedThreadPool(threadCount, Thread.ofPlatform().name("actor-", 1).factory());
        guardian = new ActorCell<>(this, null, "/user", () -> new Actor<Spawn>() {

            @Override
            public void started(ActorContext<Spawn> context) {
                guardianContext = context;
            }

            @Override
            public void receive(Spawn message, ActorContext<Spawn> context) {
                message.action.run();
            }
        }, Supervision.STOP);
        guardian.onStopped(stopped::countDown);
    }

    // Do not call this inside of an actor: use the context instead.
    public <M> ActorRef<M> spawn(String name, Supplier<? extends Actor<M>> factory, Supervision supervision) {

        CompletableFuture<ActorRef<M>> result = new CompletableFuture<>();

        guardian.tell(new Spawn(() -> {
            try {
                result.complete(guardianContext.spawn(name, factory, supervision));
            } catch (RuntimeException e) {
                result.completeExceptionally(e);
            }
        }));

        if (stopped.getCount() == 0) {
            throw new IllegalStateException("The actor system is closed.");
        }

        try {
            return result.orTimeout(10, TimeUnit.SECONDS).join();
        } catch (RuntimeException e) {
            throw e.getCause() instanceof RuntimeException cause ? cause : e;
        }
    }

    public void onDeadLetter(Consumer<DeadLetter> listener) {
        deadLetters = listener;
    }

    public void onFailure(BiConsumer<String, Throwable> listener) {
        failures = listener;
    }

    boolean execute(Runnable task) {
        try {
            threads.execute(task);
            return true;
        } catch (RejectedExecutionException e) {
            return false;
        }
    }

    void schedule(Duration delay, Runnable task) {
        try {
            timer.schedule(task, delay.toNanos(), TimeUnit.NANOSECONDS);
        } catch (RejectedExecutionException e) {
            // The system is closed.
        }
    }

    void deadLetter(DeadLetter letter) {
        deadLetters.accept(letter);
    }

    void report(String path, Throwable error) {
        failures.accept(path, error);
    }

    // Stops all actors. Messages that still wait become dead letters.
    @Override
    public void close() {
        guardian.requestStop();
        try {
            stopped.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        timer.shutdownNow();
        threads.shutdown();
    }
}
