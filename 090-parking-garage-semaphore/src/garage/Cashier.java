// 090-Cashier.java
// Author: Furkan Yavuz Genç
// Description: A single thread that handles the payments of all cars.
// Leaving cars put their tickets into a queue.

package garage;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class Cashier implements Runnable {

    private record Ticket(Car car, long parkedMillis) {
    }

    // This ticket tells the thread that no more cars will come.
    private static final Ticket CLOSED = new Ticket(null, 0);

    // One simulated hour takes 100 milliseconds and costs 2.50.
    private static final int MILLIS_PER_HOUR = 100;
    private static final int CENTS_PER_HOUR = 250;

    private final BlockingQueue<Ticket> tickets = new LinkedBlockingQueue<>();

    // Only the cashier thread writes these fields. Other threads read them
    // after join(), which makes all changes visible.
    private int customers;
    private long cents;

    public void pay(Car car, long parkedMillis) {
        tickets.add(new Ticket(car, parkedMillis));
    }

    public void close() {
        tickets.add(CLOSED);
    }

    @Override
    public void run() {

        try {
            Ticket ticket;

            // take() waits until a ticket arrives.
            while ((ticket = tickets.take()) != CLOSED) {

                // Every started hour must be paid.
                long hours = Math.max(1, Math.ceilDiv(ticket.parkedMillis(), MILLIS_PER_HOUR));
                cents += hours * CENTS_PER_HOUR;
                customers++;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public int customers() {
        return customers;
    }

    public long cents() {
        return cents;
    }
}
