// 075-WaiterStrategy.java
// Author: Furkan Yavuz Genç
// Description: Solution 2: a waiter allows only n - 1 philosophers to take
// forks. At least one of them always gets both.

package dining;

import java.util.concurrent.Semaphore;

public class WaiterStrategy implements EatingStrategy {

    private final Semaphore seats;

    public WaiterStrategy(int philosophers) {
        // The fair mode serves waiting threads in the order of their arrival.
        seats = new Semaphore(philosophers - 1, true);
    }

    @Override
    public String name() {
        return "Waiter (semaphore)";
    }

    @Override
    public void eat(Fork left, Fork right, Runnable meal) throws InterruptedException {

        seats.acquire();

        try {
            left.pickUp();

            try {
                Thread.sleep(5);
                right.pickUp();

                try {
                    meal.run();
                } finally {
                    right.putDown();
                }
            } finally {
                left.putDown();
            }
        } finally {
            seats.release();
        }
    }
}
