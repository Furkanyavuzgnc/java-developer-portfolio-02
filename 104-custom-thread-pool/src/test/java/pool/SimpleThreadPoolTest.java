// 104-SimpleThreadPoolTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the pool, including many threads that submit tasks at
// the same time.

package pool;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(20)
class SimpleThreadPoolTest {

    private static SimpleThreadPool pool(int core, int max, int queue, FullPolicy policy) {
        return new SimpleThreadPool("test", core, max, queue, 100, policy);
    }

    // A task that waits until the test opens the latch.
    private static Runnable blocker(CountDownLatch latch) {
        return () -> {
            try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };
    }

    @Test
    void returnsResultsAndReusesThreads() throws Exception {

        Set<String> threads = new HashSet<>();

        try (SimpleThreadPool pool = pool(2, 2, 100, FullPolicy.BLOCK)) {
            for (int i = 0; i < 50; i++) {
                threads.add(pool.submit(() -> Thread.currentThread().getName()).get());
            }
        }

        assertTrue(threads.size() <= 2);
    }

    @Test
    void reportsTheOriginalException() {
        try (SimpleThreadPool pool = pool(1, 1, 1, FullPolicy.BLOCK)) {
            IllegalStateException problem = new IllegalStateException("broken");
            Task<Object> task = pool.submit(() -> {
                throw problem;
            });
            assertSame(problem, assertThrows(ExecutionException.class, task::get).getCause());
        }
    }

    @Test
    void createsExtraThreadsOnlyWhenTheQueueIsFull() {

        CountDownLatch latch = new CountDownLatch(1);

        try (SimpleThreadPool pool = pool(1, 3, 2, FullPolicy.REJECT)) {

            int[] expectedThreads = {1, 1, 1, 2, 3};

            for (int expected : expectedThreads) {
                pool.submit(blocker(latch));
                assertEquals(expected, pool.stats().threads());
            }

            assertThrows(RejectedExecutionException.class, () -> pool.submit(blocker(latch)));
            latch.countDown();
        }
    }

    @Test
    void extraThreadsEndWhenIdle() throws Exception {

        CountDownLatch latch = new CountDownLatch(1);

        try (SimpleThreadPool pool = pool(1, 3, 1, FullPolicy.REJECT)) {

            for (int i = 0; i < 4; i++) {
                pool.submit(blocker(latch));
            }

            assertEquals(3, pool.stats().threads());
            latch.countDown();

            while (pool.stats().threads() > 1) {
                Thread.sleep(10);
            }

            // Wait a little longer: the core thread must stay.
            Thread.sleep(300);
            assertEquals(1, pool.stats().threads());
        }
    }

    @Test
    void callerRunsTheTaskWhenThePoolIsFull() throws Exception {

        CountDownLatch latch = new CountDownLatch(1);

        try (SimpleThreadPool pool = pool(1, 1, 1, FullPolicy.CALLER_RUNS)) {
            pool.submit(blocker(latch));
            pool.submit(blocker(latch));
            assertSame(Thread.currentThread(), pool.submit(Thread::currentThread).get());
            latch.countDown();
        }
    }

    @Test
    void shutdownFinishesWaitingTasks() throws Exception {

        AtomicInteger finished = new AtomicInteger();
        SimpleThreadPool pool = pool(1, 1, 10, FullPolicy.REJECT);

        for (int i = 0; i < 5; i++) {
            pool.submit(() -> {
                Thread.sleep(10);
                return finished.incrementAndGet();
            });
        }

        pool.shutdown();
        assertThrows(RejectedExecutionException.class, () -> pool.submit(() -> 1));
        assertTrue(pool.awaitTermination(5000));
        assertEquals(5, finished.get());
        assertEquals(0, pool.stats().threads());
    }

    @Test
    void shutdownNowInterruptsAndCancels() throws Exception {

        SimpleThreadPool pool = pool(1, 1, 10, FullPolicy.REJECT);
        CountDownLatch started = new CountDownLatch(1);
        AtomicBoolean interrupted = new AtomicBoolean();

        pool.submit(() -> {
            started.countDown();
            try {
                Thread.sleep(10_000);
            } catch (InterruptedException e) {
                interrupted.set(true);
            }
        });
        Task<Integer> waiting = pool.submit(() -> 1);

        started.await();
        assertEquals(1, pool.shutdownNow());
        assertTrue(pool.awaitTermination(5000));
        assertTrue(interrupted.get());
        assertThrows(CancellationException.class, waiting::get);
    }

    @Test
    void cancellingATaskDoesNotHarmTheWorker() throws Exception {

        try (SimpleThreadPool pool = pool(1, 1, 10, FullPolicy.BLOCK)) {

            CountDownLatch started = new CountDownLatch(1);
            Task<Integer> slow = pool.submit(() -> {
                started.countDown();
                Thread.sleep(10_000);
                return 1;
            });

            started.await();
            assertThrows(TimeoutException.class, () -> slow.get(20));
            assertTrue(slow.cancel());
            assertFalse(slow.cancel());
            assertEquals(2, pool.submit(() -> 2).get());
        }
    }

    // Every task must run exactly once, even with a very small queue.
    @Test
    void manyProducersLoseNoTask() throws Exception {

        for (int round = 0; round < 20; round++) {

            AtomicInteger counter = new AtomicInteger();

            try (SimpleThreadPool pool = new SimpleThreadPool("stress", 2, 6, 3, 1, FullPolicy.BLOCK)) {

                List<Thread> producers = new ArrayList<>();

                for (int i = 0; i < 8; i++) {
                    producers.add(Thread.startVirtualThread(() -> {
                        for (int k = 0; k < 500; k++) {
                            pool.submit((Runnable) counter::incrementAndGet);
                        }
                    }));
                }

                for (Thread producer : producers) {
                    producer.join();
                }
            }

            assertEquals(4000, counter.get());
        }
    }

    // Shutting down while others submit: a task either runs or is rejected.
    @Test
    void shutdownDuringSubmissionIsConsistent() throws Exception {

        for (int round = 0; round < 200; round++) {

            AtomicInteger accepted = new AtomicInteger();
            AtomicInteger executed = new AtomicInteger();
            SimpleThreadPool pool = new SimpleThreadPool("race", 1, 3, 4, 1, FullPolicy.BLOCK);

            Thread producer = Thread.startVirtualThread(() -> {
                try {
                    while (true) {
                        pool.submit((Runnable) executed::incrementAndGet);
                        accepted.incrementAndGet();
                    }
                } catch (RejectedExecutionException e) {
                    // The pool was closed.
                }
            });

            Thread.sleep(1);
            pool.shutdown();
            producer.join();
            assertTrue(pool.awaitTermination(5000));
            assertEquals(accepted.get(), executed.get());
        }
    }
}
