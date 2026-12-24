// 118-EventBusTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the delivery, the order and the handling of mistakes.

package bus;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EventBusTest {

    private final List<String> calls = new ArrayList<>();
    private final List<HandlerError> errors = new ArrayList<>();
    private final EventBus bus = new EventBus(Runnable::run, errors::add);

    class Parent {

        @Subscribe
        void text(String event) {
            calls.add("parent " + event);
        }

        @Subscribe
        private void secret(String event) {
            calls.add("private " + event);
        }
    }

    class Child extends Parent {

        @Override
        @Subscribe
        void text(String event) {
            calls.add("child " + event);
        }

        @Subscribe(priority = 5)
        void number(Number event) {
            calls.add("number " + event);
        }
    }

    @Test
    void deliversByTypeIncludingParentTypes() {
        bus.register(new Child());
        bus.publish(3);
        bus.publish(2.5);
        assertEquals(List.of("number 3", "number 2.5"), calls);
    }

    @Test
    void callsOverriddenMethodsOnceAndPrivateMethodsToo() {
        bus.register(new Child());
        bus.publish("x");
        assertEquals(List.of("child x", "private x"), calls);
    }

    @Test
    void respectsPrioritiesAndTheOrderOfRegistration() {

        bus.subscribe(Integer.class, event -> calls.add("first"));
        bus.subscribe(Integer.class, event -> calls.add("second"));
        bus.register(new Child());

        bus.publish(1);
        assertEquals(List.of("number 1", "first", "second"), calls);
    }

    @Test
    void nestedEventsAreDeliveredAfterwards() {

        bus.subscribe(Integer.class, event -> {
            if (event < 3) {
                bus.publish(event + 1);
            }
        });
        bus.subscribe(Integer.class, event -> calls.add("seen " + event));

        bus.publish(1);
        assertEquals(List.of("seen 1", "seen 2", "seen 3"), calls);
    }

    @Test
    void anExceptionDoesNotStopTheOthers() {

        IllegalStateException problem = new IllegalStateException("broken");
        bus.subscribe(String.class, _ -> {
            throw problem;
        });
        bus.subscribe(String.class, calls::add);

        bus.publish("x");
        assertEquals(List.of("x"), calls);
        assertSame(problem, errors.getFirst().error());
    }

    @Test
    void reportsEventsWithoutSubscriber() {
        bus.subscribe(DeadEvent.class, event -> calls.add("dead " + event.event()));
        bus.publish("x");
        assertEquals(List.of("dead x"), calls);
    }

    @Test
    void subscriptionsCanEnd() {

        Child child = new Child();
        Subscription subscription = bus.subscribe(String.class, calls::add);
        bus.register(child);
        assertThrows(IllegalArgumentException.class, () -> bus.register(child));

        subscription.cancel();
        bus.unregister(child);
        assertThrows(IllegalArgumentException.class, () -> bus.unregister(child));

        bus.publish("x");
        assertEquals(List.of(), calls);
    }

    static class WrongParameters {
        @Subscribe
        void two(String a, String b) {
        }
    }

    static class Primitive {
        @Subscribe
        void number(int a) {
        }
    }

    @Test
    void reportsMistakesDuringRegistration() {
        assertThrows(IllegalArgumentException.class, () -> bus.register(new WrongParameters()));
        assertThrows(IllegalArgumentException.class, () -> bus.register(new Primitive()));
        assertThrows(IllegalArgumentException.class, () -> bus.register("no methods"));
        assertThrows(IllegalArgumentException.class, () -> bus.publish(null));
    }

    static class AsyncSubscriber {

        private volatile Thread thread;

        @Subscribe(async = true)
        void remember(String event) {
            thread = Thread.currentThread();
        }
    }

    @Test
    void asynchronousMethodsUseAnotherThread() {

        AsyncSubscriber subscriber = new AsyncSubscriber();

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            EventBus asyncBus = new EventBus(executor, errors::add);
            asyncBus.register(subscriber);
            asyncBus.publish("x");
        }

        assertNotSame(Thread.currentThread(), subscriber.thread);
        assertEquals(0, errors.size());
    }

    // A permanent subscriber must get every event, although others come and go.
    @Test
    void registeringWhilePublishingLosesNothing() throws InterruptedException {

        AtomicInteger received = new AtomicInteger();
        bus.subscribe(Long.class, _ -> received.incrementAndGet());

        Thread changer = Thread.startVirtualThread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                bus.subscribe(Long.class, _ -> {
                }).cancel();
            }
        });

        for (long i = 0; i < 100_000; i++) {
            bus.publish(i);
        }

        changer.interrupt();
        changer.join();
        assertEquals(100_000, received.get());
    }
}
