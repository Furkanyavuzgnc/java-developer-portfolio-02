// 148-CircuitBreaker.java
// Author: Furkan Yavuz Genç
// Description: Stops calling a service that does not work at the moment.

package breaker;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/*
 *             too many failures
 *   CLOSED ----------------------> OPEN <-----------+
 *     ^                             |               |
 *     |                 after some  |               | a trial call fails
 *     |  all trial calls   time     v               |
 *     +------------------------ HALF_OPEN ----------+
 *
 * Without it, every request would wait for the timeout. The waiting threads
 * would pile up, and the failure of one service would spread to all others. A
 * break also helps the broken service to recover.
 */
public final class CircuitBreaker {

    public enum State {
        CLOSED, OPEN, HALF_OPEN
    }

    /*
     * window:       the number of recent calls that are observed
     * minimumCalls: one failure out of one call is 100 %, but says nothing
     * failureRate:  from 0 to 1
     * openTime:     the length of the break
     * trialCalls:   the number of successful calls before closing again
     */
    public record Settings(int window, int minimumCalls, double failureRate, Duration openTime, int trialCalls) {

        public Settings {
            if (window < 1 || minimumCalls < 1 || minimumCalls > window || trialCalls < 1
                    || !(failureRate > 0 && failureRate <= 1) || openTime.isNegative()) {
                throw new IllegalArgumentException("Wrong settings for the circuit breaker");
            }
        }
    }

    // calls and failures: in the current window, rejected: since the start
    public record Status(State state, int calls, int failures, long rejected) {
    }

    private final Settings settings;
    private final Predicate<RuntimeException> isFailure;
    private final Consumer<State> listener;
    private final Clock clock;

    // All following fields are protected by the lock of this object.
    private State state = State.CLOSED;
    private Instant openUntil = Instant.MIN;
    private final Deque<Boolean> recentFailures = new ArrayDeque<>();
    private int failures;
    private int trialsStarted;
    private int trialsSucceeded;
    private long rejected;

    // Increased with every change of the state. A call that started before the
    // change says nothing about the current situation.
    private int generation;

    // isFailure: "unknown city" is a normal answer and not a broken service.
    public CircuitBreaker(Settings settings, Predicate<RuntimeException> isFailure, Consumer<State> listener,
                          Clock clock) {
        this.settings = settings;
        this.isFailure = isFailure;
        this.listener = listener;
        this.clock = clock;
    }

    // The action runs without the lock, otherwise only one call at a time would
    // be possible.
    public <T> T call(Supplier<T> action) {

        int started = start();

        try {
            T result = action.get();
            finish(started, false);
            return result;
        } catch (RuntimeException e) {
            finish(started, isFailure.test(e));
            throw e;
        } catch (Error e) {
            finish(started, true);
            throw e;
        }
    }

    private synchronized int start() {

        if (state == State.OPEN && !clock.instant().isBefore(openUntil)) {
            change(State.HALF_OPEN);
        }

        if (state == State.OPEN || state == State.HALF_OPEN && trialsStarted == settings.trialCalls) {
            rejected++;
            throw new CircuitOpenException();
        }

        trialsStarted++;
        return generation;
    }

    private synchronized void finish(int started, boolean failure) {

        if (started != generation) {
            return;
        }

        if (state == State.HALF_OPEN) {
            if (failure) {
                open();
            } else if (++trialsSucceeded == settings.trialCalls) {
                change(State.CLOSED);
            }
            return;
        }

        recentFailures.addLast(failure);
        failures += failure ? 1 : 0;

        if (recentFailures.size() > settings.window && recentFailures.removeFirst()) {
            failures--;
        }
        if (failure && recentFailures.size() >= settings.minimumCalls
                && failures >= settings.failureRate * recentFailures.size()) {
            open();
        }
    }

    private void open() {
        openUntil = clock.instant().plus(settings.openTime);
        change(State.OPEN);
    }

    private void change(State newState) {
        state = newState;
        generation++;
        recentFailures.clear();
        failures = 0;
        trialsStarted = 0;
        trialsSucceeded = 0;
        listener.accept(newState);
    }

    public synchronized Status status() {
        return new Status(state, recentFailures.size(), failures, rejected);
    }
}
