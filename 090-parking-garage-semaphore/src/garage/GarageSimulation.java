// 090-GarageSimulation.java
// Author: Furkan Yavuz Genç
// Description: Sends cars to the garage. Every car is a virtual thread.

package garage;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Consumer;

public class GarageSimulation {

    private final Garage garage;
    private final Consumer<String> output;

    private final Cashier cashier = new Cashier();
    private final AtomicInteger gaveUp = new AtomicInteger();
    private final LongAdder waitedNanos = new LongAdder();

    public GarageSimulation(int capacity, Consumer<String> output) {
        this.garage = new Garage(capacity);
        this.output = output;
    }

    public GarageReport run(int cars, int averagePauseMillis, long seed) throws InterruptedException {

        Random random = new Random(seed);
        long start = System.nanoTime();
        Thread cashierThread = Thread.ofPlatform().name("Cashier").start(cashier);
        List<Thread> threads = new ArrayList<>();

        for (int number = 1; number <= cars; number++) {

            Car car = new Car(number, 50 + random.nextInt(300), 100 + random.nextInt(300));
            threads.add(Thread.ofVirtual().name(car.toString()).start(() -> visit(car)));
            Thread.sleep(random.nextInt(2 * averagePauseMillis + 1));
        }

        for (Thread thread : threads) {
            thread.join();
        }

        // All cars are gone, so the closing ticket is really the last one.
        cashier.close();
        cashierThread.join();

        return new GarageReport(cars, cashier.customers(), gaveUp.get(), garage.highestOccupancy(),
                waitedNanos.sum() / 1e6 / cars, cashier.cents(), (System.nanoTime() - start) / 1_000_000);
    }

    private void visit(Car car) {

        long arrival = System.nanoTime();

        try {
            int space = garage.enter(car);
            waitedNanos.add(System.nanoTime() - arrival);

            if (space == 0) {
                gaveUp.incrementAndGet();
                output.accept(car + " gives up after " + car.patienceMillis() + " ms");
                return;
            }

            output.accept(car + " parks on space " + space + " (" + garage.freeSpaces() + " free, "
                    + garage.waitingCars() + " waiting)");

            long parkedAt = System.nanoTime();

            try {
                Thread.sleep(car.parkingMillis());
            } finally {
                garage.leave(space);
            }

            cashier.pay(car, (System.nanoTime() - parkedAt) / 1_000_000);
            output.accept(car + " leaves space " + space);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
