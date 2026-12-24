// 142-ActorCell.java
// Author: Furkan Yavuz Genç
// Description: Everything around an actor: mailbox, state, children and
// failures.

package actor;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

final class ActorCell<M> implements ActorRef<M>, ActorContext<M> {

    // Messages of the library itself. They are handled before normal ones.
    private sealed interface Signal {

        record Start() implements Signal {
        }

        record Stop() implements Signal {
        }

        record Resume() implements Signal {
        }

        record Restart() implements Signal {
        }

        record ChildFailed(ActorCell<?> child, Throwable error) implements Signal {
        }

        record ChildStopped(ActorCell<?> child) implements Signal {
        }

        record Watch(Runnable action) implements Signal {
        }
    }

    private enum State {
        RUNNING,
        // After a failure, until the parent has decided
        WAITING,
        // These two wait until all children have stopped.
        RESTARTING, STOPPING,
        STOPPED
    }

    // After this number of messages, other actors get a chance.
    private static final int BATCH = 50;

    private final ActorSystem system;
    private final ActorCell<?> parent;
    private final String path;
    private final Supplier<? extends Actor<M>> factory;
    private final Supervision supervision;

    private final Queue<M> mailbox = new ConcurrentLinkedQueue<>();
    private final Queue<Signal> signals = new ConcurrentLinkedQueue<>();

    // true while the actor is in the queue of the thread pool or running. This
    // guarantees that never two threads work for the same actor.
    private final AtomicBoolean scheduled = new AtomicBoolean();

    // The following fields are only used by the thread that runs the actor.
    // "scheduled" passes them safely from one thread to the next.
    private Actor<M> actor;
    private State state = State.WAITING;
    private final Map<String, ActorCell<?>> children = new LinkedHashMap<>();
    private final List<ActorCell<?>> escalated = new ArrayList<>();
    private final List<Runnable> watchers = new ArrayList<>();
    private final Deque<Long> restarts = new ArrayDeque<>();

    ActorCell(ActorSystem system, ActorCell<?> parent, String path, Supplier<? extends Actor<M>> factory,
              Supervision supervision) {
        this.system = system;
        this.parent = parent;
        this.path = path;
        this.factory = factory;
        this.supervision = supervision;
        signal(new Signal.Start());
    }

    // ----- Called by any thread -----

    @Override
    public void tell(M message) {
        if (message == null) {
            throw new IllegalArgumentException("A message must not be null.");
        }
        mailbox.add(message);
        schedule();
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public String toString() {
        return path;
    }

    private void signal(Signal signal) {
        signals.add(signal);
        schedule();
    }

    void requestStop() {
        signal(new Signal.Stop());
    }

    void onStopped(Runnable action) {
        signal(new Signal.Watch(action));
    }

    private void schedule() {
        if (scheduled.compareAndSet(false, true) && !system.execute(this::run)) {
            // The system has ended, so nobody will ever read the messages.
            scheduled.set(false);
            discardMessages();
        }
    }

    // ----- Called by one thread at a time -----

    private void run() {

        handleSignals();

        for (int i = 0; i < BATCH && state == State.RUNNING; i++) {

            M message = mailbox.poll();

            if (message == null) {
                break;
            }

            try {
                actor.receive(message, this);
            } catch (Throwable e) {
                fail(e);
            }

            handleSignals();
        }

        if (state == State.STOPPED) {
            discardMessages();
        }

        scheduled.set(false);

        // Something could have arrived between the last look and this line.
        if (!signals.isEmpty() || !mailbox.isEmpty() && (state == State.RUNNING || state == State.STOPPED)) {
            schedule();
        }
    }

    private void handleSignals() {
        Signal signal;
        while ((signal = signals.poll()) != null) {
            if (state == State.STOPPED) {
                if (signal instanceof Signal.Watch(var action)) {
                    action.run();
                }
                continue;
            }
            switch (signal) {
                case Signal.Start _ -> create();
                case Signal.Stop _ -> stopNow();
                case Signal.Watch(var action) -> watchers.add(action);
                case Signal.Resume _ -> {
                    if (state == State.WAITING) {
                        state = State.RUNNING;
                        // Nobody has repaired these children.
                        escalated.forEach(ActorCell::requestStop);
                        escalated.clear();
                    }
                }
                case Signal.Restart _ -> {
                    if (state == State.WAITING) {
                        state = State.RESTARTING;
                        children.values().forEach(ActorCell::requestStop);
                        continueWithoutChildren();
                    }
                }
                case Signal.ChildFailed(var child, var error) -> decide(child, error);
                case Signal.ChildStopped(var child) -> {
                    children.values().remove(child);
                    continueWithoutChildren();
                }
            }
        }
    }

    private void create() {
        try {
            actor = factory.get();
            state = State.RUNNING;
            actor.started(this);
        } catch (Throwable e) {
            fail(e);
        }
    }

    private void fail(Throwable error) {
        // stopSelf() was already called, so the error changes nothing.
        if (state == State.RUNNING || state == State.WAITING) {
            state = State.WAITING;
            parent.signal(new Signal.ChildFailed(this, error));
        }
    }

    private void stopNow() {
        if (state != State.STOPPING) {
            state = State.STOPPING;
            children.values().forEach(ActorCell::requestStop);
            continueWithoutChildren();
        }
    }

    // A parent stops after its children, so they can use it until the end.
    private void continueWithoutChildren() {

        if (!children.isEmpty() || state != State.RESTARTING && state != State.STOPPING) {
            return;
        }

        boolean restart = state == State.RESTARTING;
        escalated.clear();

        if (actor != null) {
            try {
                actor.stopped();
            } catch (Throwable e) {
                system.report(path, e);
            }
            actor = null;
        }

        if (restart) {
            state = State.WAITING;
            create();
            return;
        }

        state = State.STOPPED;
        watchers.forEach(Runnable::run);
        if (parent != null) {
            parent.signal(new Signal.ChildStopped(this));
        }
    }

    // The parent decides about a child.
    private void decide(ActorCell<?> child, Throwable error) {

        system.report(child.path, error);
        Supervision.Decision decision;

        try {
            decision = child.supervision.decider().apply(error);
        } catch (RuntimeException e) {
            system.report(path, e);
            decision = Supervision.Decision.STOP;
        }

        switch (decision) {
            case RESUME -> {
                // Without an object (the constructor failed) resuming is
                // impossible, so this is a restart.
                child.signal(child.actor == null ? new Signal.Restart() : new Signal.Resume());
            }
            case RESTART -> {
                if (child.mayRestart()) {
                    child.signal(new Signal.Restart());
                } else {
                    child.requestStop();
                }
            }
            case STOP -> child.requestStop();
            case ESCALATE -> {
                if (parent == null) {
                    child.requestStop();
                } else {
                    // The child waits together with this actor. A restart or
                    // stop of this actor also ends all of its children.
                    escalated.add(child);
                    fail(error);
                }
            }
        }
    }

    // The child is waiting, so its fields can be used by the parent. The
    // signal queues guarantee that both threads see the current values.
    private boolean mayRestart() {
        long now = System.nanoTime();
        while (!restarts.isEmpty() && now - restarts.peekFirst() > supervision.period().toNanos()) {
            restarts.removeFirst();
        }
        restarts.addLast(now);
        return restarts.size() <= supervision.maxRestarts();
    }

    private void discardMessages() {
        M message;
        while ((message = mailbox.poll()) != null) {
            system.deadLetter(new DeadLetter(message, path));
        }
    }

    // ----- ActorContext -----

    @Override
    public ActorRef<M> self() {
        return this;
    }

    @Override
    public <C> ActorRef<C> spawn(String name, Supplier<? extends Actor<C>> childFactory, Supervision childSupervision) {
        if (!name.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("This name is not allowed: " + name);
        }
        if (children.containsKey(name)) {
            throw new IllegalArgumentException(path + " already has a child with the name " + name + ".");
        }
        if (state != State.RUNNING) {
            throw new IllegalStateException(path + " is stopping.");
        }
        ActorCell<C> child = new ActorCell<>(system, this, path + "/" + name, childFactory, childSupervision);
        children.put(name, child);
        return child;
    }

    @Override
    public void stop(ActorRef<?> child) {
        if (!(child instanceof ActorCell<?> cell) || cell.parent != this) {
            throw new IllegalArgumentException(child.path() + " is not a child of " + path + ".");
        }
        cell.requestStop();
    }

    @Override
    public void stopSelf() {
        requestStop();
    }

    @Override
    public void watch(ActorRef<?> other, M message) {
        if (!(other instanceof ActorCell<?> cell)) {
            throw new IllegalArgumentException(other.path() + " cannot be watched.");
        }
        cell.onStopped(() -> tell(message));
    }

    @Override
    public void tellLater(Duration delay, M message) {
        system.schedule(delay, () -> tell(message));
    }
}
