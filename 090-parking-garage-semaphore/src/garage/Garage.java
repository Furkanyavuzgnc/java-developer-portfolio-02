// 090-Garage.java
// Author: Furkan Yavuz Genç
// Description: The garage. A semaphore counts free spaces and a blocking
// queue hands out their numbers.

package garage;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class Garage {

    private final int capacity;

    // One permit for each free space. "true" means: first come, first served.
    private final Semaphore permits;

    // Every permit belongs to exactly one number in this queue.
    private final BlockingQueue<Integer> freeSpaces = new LinkedBlockingQueue<>();

    private final AtomicInteger parked = new AtomicInteger();
    private final AtomicInteger highest = new AtomicInteger();

    public Garage(int capacity) {

        if (capacity < 1) {
            throw new IllegalArgumentException("The garage needs at least one space.");
        }

        this.capacity = capacity;
        permits = new Semaphore(capacity, true);

        for (int space = 1; space <= capacity; space++) {
            freeSpaces.add(space);
        }
    }

    // Wait for a free space, but not longer than the driver wants.
    // Returns the number of the space or 0 when the driver gives up.
    public int enter(Car car) throws InterruptedException {

        if (!permits.tryAcquire(car.patienceMillis(), TimeUnit.MILLISECONDS)) {
            return 0;
        }

        // The permit guarantees that a number is available.
        int space = freeSpaces.remove();
        int now = parked.incrementAndGet();
        highest.accumulateAndGet(now, Math::max);
        return space;
    }

    // The number must come back before the permit. In the other order, the next
    // car could enter and find an empty queue.
    public void leave(int space) {
        parked.decrementAndGet();
        freeSpaces.add(space);
        permits.release();
    }

    public int capacity() {
        return capacity;
    }

    public int freeSpaces() {
        return permits.availablePermits();
    }

    // An estimate, because other threads may arrive at the same moment.
    public int waitingCars() {
        return permits.getQueueLength();
    }

    // The largest number of cars that were parked at the same time.
    public int highestOccupancy() {
        return highest.get();
    }
}
