// 118-EventBusDemo.java
// Author: Furkan Yavuz Genç
// Description: A small online shop whose parts communicate only with events.

package demo;

import bus.DeadEvent;
import bus.EventBus;
import bus.Subscribe;
import bus.Subscription;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EventBusDemo {

    // Subscribers can ask for a single event or for the whole family.
    sealed interface OrderEvent {
        int orderId();
    }

    record OrderPlaced(int orderId, String product, int quantity) implements OrderEvent {
    }

    record OrderShipped(int orderId) implements OrderEvent {
    }

    record StockLow(String product, int left) {
    }

    record PriceChanged(String product) {
    }

    static class Warehouse {

        private final EventBus bus;
        private final Map<String, Integer> stock = new HashMap<>(Map.of("lamp", 5, "chair", 20));

        Warehouse(EventBus bus) {
            this.bus = bus;
        }

        @Subscribe(priority = 10)
        void onOrder(OrderPlaced order) {

            int left = stock.merge(order.product(), -order.quantity(), Integer::sum);

            if (left < 0) {
                stock.merge(order.product(), order.quantity(), Integer::sum);
                throw new IllegalStateException("Not enough stock for " + order.product());
            }

            System.out.println("  Warehouse: packed " + order.quantity() + " x " + order.product());
            bus.publish(new OrderShipped(order.orderId()));

            if (left < 3) {
                bus.publish(new StockLow(order.product(), left));
            }
        }
    }

    static class MailService {

        @Subscribe(async = true)
        void onShipped(OrderShipped event) throws InterruptedException {
            Thread.sleep(100);
            System.out.println("  Mail: order " + event.orderId() + " is on its way ("
                    + (Thread.currentThread().isVirtual() ? "background thread)" : "main thread)"));
        }
    }

    static class AuditLog {

        // Receives all events that implement the interface.
        @Subscribe
        void onAny(OrderEvent event) {
            System.out.println("  Audit: " + event);
        }

        @Subscribe
        void onDead(DeadEvent event) {
            System.out.println("  Audit: nobody was interested in " + event.event());
        }
    }

    public static void main(String[] args) {

        System.out.println("===== EVENT BUS =====");

        // Closing the executor waits for the asynchronous subscribers.
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {

            EventBus bus = new EventBus(executor, problem ->
                    System.out.println("  Problem in " + problem.handler() + ": " + problem.error().getMessage()));

            bus.register(new Warehouse(bus));
            bus.register(new MailService());
            bus.register(new AuditLog());
            Subscription alarm = bus.subscribe(StockLow.class, event ->
                    System.out.println("  Purchasing: only " + event.left() + " x " + event.product() + " left"));

            System.out.println("\nOrder 1:");
            bus.publish(new OrderPlaced(1, "chair", 2));

            System.out.println("\nOrder 2 leaves only a small stock:");
            bus.publish(new OrderPlaced(2, "lamp", 4));

            System.out.println("\nOrder 3 is too large. The other subscribers still work:");
            bus.publish(new OrderPlaced(3, "lamp", 9));

            System.out.println("\nAn event without a subscriber:");
            bus.publish(new PriceChanged("chair"));

            alarm.cancel();
            System.out.println("\nThe rest is done in the background:");
        }
    }
}
