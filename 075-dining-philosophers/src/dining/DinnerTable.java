// 075-DinnerTable.java
// Author: Furkan Yavuz Genç
// Description: Starts one thread for each philosopher and a watchdog that
// notices when nobody makes progress anymore.

package dining;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicIntegerArray;

public class DinnerTable {

    private static final long DEADLOCK_AFTER_MS = 1000;

    private final int philosophers;
    private final int mealsPerPhilosopher;
    private final boolean verbose;

    public DinnerTable(int philosophers, int mealsPerPhilosopher, boolean verbose) {
        this.philosophers = philosophers;
        this.mealsPerPhilosopher = mealsPerPhilosopher;
        this.verbose = verbose;
    }

    public DinnerResult serve(EatingStrategy strategy) throws InterruptedException {

        List<Fork> forks = new ArrayList<>();

        for (int i = 0; i < philosophers; i++) {
            forks.add(new Fork(i));
        }

        AtomicIntegerArray meals = new AtomicIntegerArray(philosophers);
        List<Thread> threads = new ArrayList<>();
        long start = System.nanoTime();

        for (int i = 0; i < philosophers; i++) {

            int seat = i;
            Fork left = forks.get(seat);
            Fork right = forks.get((seat + 1) % philosophers);

            threads.add(Thread.ofPlatform().name("Philosopher " + (seat + 1))
                    .start(() -> live(strategy, left, right, seat, meals)));
        }

        boolean deadlocked = watch(threads, meals);

        // Read the owners before the interrupted threads release their forks.
        List<String> owners = forks.stream().map(Fork::owner).toList();

        if (deadlocked) {
            threads.forEach(Thread::interrupt);
        }

        for (Thread thread : threads) {
            thread.join();
        }

        List<Integer> counts = new ArrayList<>();
        for (int i = 0; i < philosophers; i++) {
            counts.add(meals.get(i));
        }

        return new DinnerResult(strategy.name(), counts, deadlocked, deadlocked ? owners : List.of(),
                (System.nanoTime() - start) / 1_000_000);
    }

    // The life of a philosopher: think and eat until the meals are finished.
    private void live(EatingStrategy strategy, Fork left, Fork right, int seat, AtomicIntegerArray meals) {

        try {
            for (int meal = 1; meal <= mealsPerPhilosopher; meal++) {

                Thread.sleep(2);

                int number = meal;
                strategy.eat(left, right, () -> {
                    meals.incrementAndGet(seat);

                    if (verbose) {
                        System.out.println("  " + Thread.currentThread().getName() + " eats meal " + number
                                + " with forks " + left.number() + " and " + right.number());
                    }
                });
            }
        } catch (InterruptedException e) {
            // The watchdog ended the dinner. The finally blocks released all forks.
            Thread.currentThread().interrupt();
        }
    }

    // Returns true when no philosopher has eaten for a full second.
    private boolean watch(List<Thread> threads, AtomicIntegerArray meals) throws InterruptedException {

        String lastProgress = "";
        long lastChange = System.nanoTime();

        while (threads.stream().anyMatch(Thread::isAlive)) {

            Thread.sleep(20);
            String progress = meals.toString();

            if (!progress.equals(lastProgress)) {
                lastProgress = progress;
                lastChange = System.nanoTime();
            } else if (System.nanoTime() - lastChange > DEADLOCK_AFTER_MS * 1_000_000) {
                return true;
            }
        }

        return false;
    }
}
