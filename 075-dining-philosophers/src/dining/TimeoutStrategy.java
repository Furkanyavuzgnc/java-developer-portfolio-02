// 075-TimeoutStrategy.java
// Author: Furkan Yavuz Genç
// Description: Solution 3: wait only a short time for the second fork. If it
// is not free, put the first one down and try again later.

package dining;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

public class TimeoutStrategy implements EatingStrategy {

    private final AtomicInteger retries = new AtomicInteger();

    @Override
    public String name() {
        return "Timeout (tryLock)";
    }

    public int retries() {
        return retries.get();
    }

    @Override
    public void eat(Fork left, Fork right, Runnable meal) throws InterruptedException {

        while (true) {

            left.pickUp();

            try {
                Thread.sleep(5);

                if (right.tryPickUp(10)) {
                    try {
                        meal.run();
                        return;
                    } finally {
                        right.putDown();
                    }
                }
            } finally {
                left.putDown();
            }

            // Without a random break all threads could repeat the same steps
            // forever at the same time. This problem is called a livelock.
            retries.incrementAndGet();
            Thread.sleep(ThreadLocalRandom.current().nextInt(1, 15));
        }
    }
}
