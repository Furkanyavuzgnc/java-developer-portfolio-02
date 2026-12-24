// 148-CircuitBreakerTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the states with a clock that is controlled by the test.

package breaker;

import breaker.CircuitBreaker.State;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CircuitBreakerTest {

    private Instant now = Instant.parse("2030-01-01T00:00:00Z");
    private final List<State> changes = new ArrayList<>();

    private final Clock clock = new Clock() {

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    };

    // Window 4, at least 2 calls, 50 %, 10 seconds, 2 trial calls
    private final CircuitBreaker breaker = new CircuitBreaker(
            new CircuitBreaker.Settings(4, 2, 0.5, Duration.ofSeconds(10), 2),
            error -> !(error instanceof IllegalArgumentException), changes::add, clock);

    private void succeed() {
        assertEquals("ok", breaker.call(() -> "ok"));
    }

    private void fail(RuntimeException error) {
        assertEquals(error, assertThrows(RuntimeException.class, () -> breaker.call(() -> {
            throw error;
        })));
    }

    private void fail() {
        fail(new IllegalStateException("broken"));
    }

    private void assertRejected() {
        AtomicInteger calls = new AtomicInteger();
        assertThrows(CircuitOpenException.class, () -> breaker.call(calls::incrementAndGet));
        assertEquals(0, calls.get());
    }

    private void assertState(State state) {
        assertEquals(state, breaker.status().state());
    }

    @Test
    void waitsForTheMinimumNumberOfCalls() {
        fail();
        assertState(State.CLOSED);
        fail();
        assertState(State.OPEN);
        assertRejected();
        assertEquals(1, breaker.status().rejected());
    }

    @Test
    void oldFailuresLeaveTheWindow() {
        succeed();
        succeed();
        succeed();
        fail();
        for (int i = 0; i < 3; i++) {
            succeed();
        }
        // Without the window, this would be the second of eight calls.
        fail();
        assertEquals(new CircuitBreaker.Status(State.CLOSED, 4, 1, 0), breaker.status());
        fail();
        assertState(State.OPEN);
    }

    @Test
    void normalAnswersAreNoFailures() {
        for (int i = 0; i < 10; i++) {
            fail(new IllegalArgumentException("unknown city"));
        }
        assertState(State.CLOSED);
    }

    @Test
    void closesAfterSuccessfulTrialCalls() {
        fail();
        fail();
        now = now.plusMillis(9_999);
        assertRejected();
        now = now.plusMillis(1);
        succeed();
        assertState(State.HALF_OPEN);
        succeed();
        assertState(State.CLOSED);
        // The old failures are forgotten.
        fail();
        assertState(State.CLOSED);
        assertEquals(List.of(State.OPEN, State.HALF_OPEN, State.CLOSED), changes);
    }

    @Test
    void opensAgainIfATrialCallFails() {
        fail();
        fail();
        now = now.plusSeconds(10);
        succeed();
        fail();
        assertRejected();
        now = now.plusSeconds(9);
        assertRejected();
        now = now.plusSeconds(1);
        succeed();
        succeed();
        assertState(State.CLOSED);
    }

    @Test
    void ignoresCallsFromTheTimeBeforeAChange() {
        now = now.plusSeconds(1);
        // While this call is running, two others open the circuit breaker.
        assertEquals("late", breaker.call(() -> {
            fail();
            fail();
            now = now.plusSeconds(10);
            succeed();
            return "late";
        }));
        // The late success must not count as the second trial call.
        assertState(State.HALF_OPEN);
    }

    @Test
    void allowsOnlyAFewTrialCallsAtTheSameTime() throws InterruptedException {

        fail();
        fail();
        now = now.plusSeconds(10);
        CountDownLatch allDecided = new CountDownLatch(50);
        AtomicInteger executed = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        try (ExecutorService threads = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 50; i++) {
                threads.submit(() -> {
                    try {
                        breaker.call(() -> {
                            executed.incrementAndGet();
                            allDecided.countDown();
                            await(allDecided);
                            return null;
                        });
                    } catch (CircuitOpenException e) {
                        rejected.incrementAndGet();
                        allDecided.countDown();
                    }
                });
            }
        }

        assertEquals(2, executed.get());
        assertEquals(48, rejected.get());
        assertState(State.CLOSED);
    }

    private static void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(10, TimeUnit.SECONDS));
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
