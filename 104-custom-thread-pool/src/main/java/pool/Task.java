// 104-Task.java
// Author: Furkan Yavuz Genç
// Description: A task whose result will be available later. It is a small
// version of a Future.

package pool;

import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

public final class Task<T> {

    private enum State {
        WAITING, RUNNING, SUCCEEDED, FAILED, CANCELLED
    }

    private final Callable<T> work;

    private State state = State.WAITING;
    private T result;
    private Throwable error;
    private Thread runner;

    Task(Callable<T> work) {
        this.work = work;
    }

    // Called by a worker thread.
    void run() {

        synchronized (this) {
            if (state != State.WAITING) {
                return;
            }
            state = State.RUNNING;
            runner = Thread.currentThread();
        }

        T value = null;
        Throwable problem = null;

        // The work runs without the lock, otherwise get() could not even look
        // at the state.
        try {
            value = work.call();
        } catch (Throwable e) {
            problem = e;
        }

        synchronized (this) {
            runner = null;

            if (state == State.RUNNING) {
                result = value;
                error = problem;
                state = problem == null ? State.SUCCEEDED : State.FAILED;
                notifyAll();
            }
        }
    }

    public T get() throws InterruptedException, ExecutionException {
        synchronized (this) {
            while (!isDone()) {
                wait();
            }
            return report();
        }
    }

    public T get(long millis) throws InterruptedException, ExecutionException, TimeoutException {

        long deadline = System.nanoTime() + millis * 1_000_000;

        synchronized (this) {
            while (!isDone()) {
                long remaining = (deadline - System.nanoTime()) / 1_000_000;
                if (remaining <= 0) {
                    throw new TimeoutException("The task did not finish within " + millis + " ms.");
                }
                wait(remaining);
            }
            return report();
        }
    }

    // The original exception becomes the cause. Its stack trace shows where
    // the problem happened in the worker thread.
    private T report() throws ExecutionException {
        return switch (state) {
            case SUCCEEDED -> result;
            case CANCELLED -> throw new CancellationException("The task was cancelled.");
            default -> throw new ExecutionException(error);
        };
    }

    // A waiting task never starts. A running task is interrupted, but it must
    // react to the interruption by itself.
    public synchronized boolean cancel() {

        if (isDone()) {
            return false;
        }

        if (runner != null) {
            runner.interrupt();
        }

        state = State.CANCELLED;
        notifyAll();
        return true;
    }

    public synchronized boolean isDone() {
        return state != State.WAITING && state != State.RUNNING;
    }
}
