// 118-EventBus.java
// Author: Furkan Yavuz Genç
// Description: Connects publishers and subscribers, which do not know each
// other.

package bus;

import bus.HandlerFinder.HandlerMethod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class EventBus {

    // One subscriber method or lambda.
    private record Handler(Object owner, Class<?> eventType, String name, int priority, boolean async,
                           ThrowingConsumer action) {
    }

    @FunctionalInterface
    private interface ThrowingConsumer {
        void accept(Object event) throws Throwable;
    }

    // This list is never changed. Every change creates a new list and replaces
    // the old one in a single step, so publishing needs no lock. This is good,
    // because events are published much more often than subscribers change.
    private volatile List<Handler> handlers = List.of();

    // Events that were published by a subscriber wait here until all
    // subscribers have received the current one.
    private final ThreadLocal<Deque<Object>> waiting = new ThreadLocal<>();

    private final Executor asyncExecutor;
    private final Consumer<HandlerError> errorHandler;

    public EventBus(Executor asyncExecutor, Consumer<HandlerError> errorHandler) {
        this.asyncExecutor = asyncExecutor;
        this.errorHandler = errorHandler;
    }

    // Register all methods with @Subscribe of this object.
    public void register(Object subscriber) {

        List<Handler> found = new ArrayList<>();

        for (HandlerMethod method : HandlerFinder.find(subscriber.getClass())) {
            found.add(new Handler(subscriber, method.eventType(), method.name(), method.priority(), method.async(),
                    event -> method.handle().invoke(subscriber, event)));
        }

        synchronized (this) {
            // Compare the identity: two equal objects are still two subscribers.
            if (handlers.stream().anyMatch(handler -> handler.owner() == subscriber)) {
                throw new IllegalArgumentException("This object is already registered.");
            }
            addAll(found);
        }
    }

    public void unregister(Object subscriber) {
        if (!remove(handler -> handler.owner() == subscriber)) {
            throw new IllegalArgumentException("This object is not registered.");
        }
    }

    // The alternative without annotations.
    public <T> Subscription subscribe(Class<T> eventType, Consumer<? super T> action) {

        Object owner = new Object();
        Handler handler = new Handler(owner, eventType, "lambda for " + eventType.getSimpleName(), 0, false,
                event -> action.accept(eventType.cast(event)));

        addAll(List.of(handler));
        return () -> remove(item -> item.owner() == owner);
    }

    // Sorting is stable: with the same priority, the older one is called first.
    private synchronized void addAll(List<Handler> added) {
        List<Handler> all = new ArrayList<>(handlers);
        all.addAll(added);
        all.sort(Comparator.comparingInt(Handler::priority).reversed());
        handlers = List.copyOf(all);
    }

    private synchronized boolean remove(Predicate<Handler> condition) {
        List<Handler> rest = handlers.stream().filter(condition.negate()).toList();
        boolean changed = rest.size() < handlers.size();
        handlers = rest;
        return changed;
    }

    /*
     * Every subscriber for the class of the event, a parent class or an
     * interface receives the event. An event that is published meanwhile by the
     * same thread is delivered afterwards. Otherwise subscribers would see
     * events in different orders.
     */
    public void publish(Object event) {

        if (event == null) {
            throw new IllegalArgumentException("null cannot be published.");
        }

        Deque<Object> queue = waiting.get();

        if (queue != null) {
            queue.addLast(event);
            return;
        }

        queue = new ArrayDeque<>(List.of(event));
        waiting.set(queue);

        try {
            while (!queue.isEmpty()) {
                deliver(queue.removeFirst());
            }
        } finally {
            waiting.remove();
        }
    }

    private void deliver(Object event) {

        boolean received = false;

        for (Handler handler : handlers) {
            if (handler.eventType().isInstance(event)) {
                received = true;
                if (handler.async()) {
                    asyncExecutor.execute(() -> call(handler, event));
                } else {
                    call(handler, event);
                }
            }
        }

        if (!received && !(event instanceof DeadEvent)) {
            deliver(new DeadEvent(event));
        }
    }

    // A broken subscriber must not prevent the others from getting the event.
    private void call(Handler handler, Object event) {
        try {
            handler.action().accept(event);
        } catch (Throwable e) {
            errorHandler.accept(new HandlerError(event, handler.name(), e));
        }
    }
}
