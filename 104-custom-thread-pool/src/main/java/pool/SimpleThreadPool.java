// 104-SimpleThreadPool.java
// Author: Furkan Yavuz Genç
// Description: The thread pool. Core threads always stay, extra threads are
// created under load and end when they have nothing to do.

package pool;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.RejectedExecutionException;

public final class SimpleThreadPool implements AutoCloseable {

    private final String name;
    private final int coreThreads;
    private final int maxThreads;
    private final long idleMillis;
    private final FullPolicy fullPolicy;
    private final BoundedQueue<Task<?>> queue;

    // All fields below are protected by "synchronized (workers)".
    private final Set<Worker> workers = new HashSet<>();
    private int threadNumber;
    private int activeThreads;
    private long completedTasks;
    private boolean shutdown;

    public SimpleThreadPool(String name, int coreThreads, int maxThreads, int queueCapacity,
                            long idleMillis, FullPolicy fullPolicy) {

        if (coreThreads < 1 || maxThreads < coreThreads || idleMillis < 1) {
            throw new IllegalArgumentException("Required: 1 <= core threads <= max threads, idle time >= 1 ms.");
        }

        this.name = name;
        this.coreThreads = coreThreads;
        this.maxThreads = maxThreads;
        this.idleMillis = idleMillis;
        this.fullPolicy = fullPolicy;
        this.queue = new BoundedQueue<>(queueCapacity);
    }

    private final class Worker implements Runnable {

        private Task<?> next;
        private Thread thread;

        private Worker(Task<?> first) {
            next = first;
        }

        @Override
        public void run() {

            try {
                while (next != null || (next = nextTask()) != null) {

                    count(1, 0);

                    try {
                        next.run();
                    } finally {
                        count(-1, 1);
                        next = null;

                        // An interruption belongs only to the finished task.
                        // After shutdownNow the closed queue ends the thread.
                        Thread.interrupted();
                    }
                }
            } finally {
                removeWorker(this);
            }
        }

        // Returns null when this thread should end.
        private Task<?> nextTask() {

            while (true) {
                try {
                    Task<?> task = queue.take(idleMillis);

                    if (task != null) {
                        return task;
                    }

                    synchronized (workers) {
                        // Time over or closed. Core threads stay while the pool
                        // is open. The check is made again for the queue,
                        // because a task may have arrived right now.
                        if (queue.isEmpty() && (shutdown || workers.size() > coreThreads)) {
                            workers.remove(this);
                            workers.notifyAll();
                            return null;
                        }
                    }
                } catch (InterruptedException e) {
                    // A late cancel() of the previous task. Simply continue.
                }
            }
        }
    }

    private void count(int active, int completed) {
        synchronized (workers) {
            activeThreads += active;
            completedTasks += completed;
        }
    }

    private void removeWorker(Worker worker) {
        synchronized (workers) {
            workers.remove(worker);
            workers.notifyAll();
        }
    }

    public Task<Void> submit(Runnable work) {
        return submit(() -> {
            work.run();
            return null;
        });
    }

    // The order of the attempts: core thread, queue, extra thread, policy.
    public <T> Task<T> submit(Callable<T> work) {

        Task<T> task = new Task<>(work);

        if (startWorker(task, coreThreads)) {
            return task;
        }

        if (queue.offer(task)) {
            return task;
        }

        if (startWorker(task, maxThreads)) {
            return task;
        }

        switch (fullPolicy) {
            case REJECT -> throw new RejectedExecutionException("The queue is full.");
            case CALLER_RUNS -> task.run();
            case BLOCK -> {
                try {
                    if (!queue.put(task)) {
                        throw new RejectedExecutionException("The pool was shut down.");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RejectedExecutionException("Interrupted while waiting for a free place.", e);
                }
            }
        }

        return task;
    }

    private boolean startWorker(Task<?> task, int limit) {

        synchronized (workers) {

            if (shutdown) {
                throw new RejectedExecutionException("The pool was shut down.");
            }
            if (workers.size() >= limit) {
                return false;
            }

            Worker worker = new Worker(task);
            worker.thread = Thread.ofPlatform().name(name + "-" + (++threadNumber)).unstarted(worker);
            workers.add(worker);
            worker.thread.start();
            return true;
        }
    }

    // Finish all waiting tasks but accept no new ones.
    public void shutdown() {
        synchronized (workers) {
            // Close the queue first. In the other order, the last thread could
            // end while a new task still gets into the queue and is forgotten.
            queue.close();
            shutdown = true;
        }
    }

    // Try to stop as fast as possible. Returns the number of tasks that were
    // never started.
    public int shutdownNow() {

        shutdown();
        List<Task<?>> rest = queue.drain();

        // Cancelling is important: somebody may wait for the result with get().
        rest.forEach(Task::cancel);

        synchronized (workers) {
            workers.forEach(worker -> worker.thread.interrupt());
        }

        return rest.size();
    }

    // Returns true when all threads have ended in time.
    public boolean awaitTermination(long millis) throws InterruptedException {

        long deadline = System.nanoTime() + millis * 1_000_000;

        synchronized (workers) {
            while (!shutdown || !workers.isEmpty()) {
                long remaining = (deadline - System.nanoTime()) / 1_000_000;
                if (remaining <= 0) {
                    return false;
                }
                workers.wait(remaining);
            }
            return true;
        }
    }

    public PoolStats stats() {
        synchronized (workers) {
            return new PoolStats(workers.size(), activeThreads, queue.size(), completedTasks);
        }
    }

    // Makes the pool usable in a try-with-resources block.
    @Override
    public void close() {

        shutdown();

        try {
            while (!awaitTermination(1000)) {
                // Long tasks are allowed to finish.
                Thread.onSpinWait();
            }
        } catch (InterruptedException e) {
            shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
