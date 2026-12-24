// 083-Supermarket.java
// Author: Furkan Yavuz Genç
// Description: The model: customers arrive, wait, are served and leave.
// Arrivals and service times are random.

package market;

import simulation.Simulator;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

public class Supermarket {

    private record Customer(double arrival, double serviceTime) {
    }

    private final Settings settings;
    private final Simulator simulator = new Simulator();

    // Two generators: the customers of a day stay the same when only the
    // number of checkouts or the policy changes. This makes a fair comparison.
    private final Random customerRandom;
    private final Random choiceRandom;

    private final List<Deque<Customer>> queues = new ArrayList<>();
    private final boolean[] busy;
    private final List<Double> waits = new ArrayList<>();

    private double busyMinutes;
    private int longestQueue;

    public Supermarket(Settings settings, long seed) {

        this.settings = settings;
        customerRandom = new Random(seed);
        choiceRandom = new Random(seed + 1);
        busy = new boolean[settings.checkouts()];

        int numberOfQueues = settings.policy() == QueuePolicy.SINGLE_QUEUE ? 1 : settings.checkouts();
        IntStream.range(0, numberOfQueues).forEach(_ -> queues.add(new ArrayDeque<>()));
    }

    public Report run() {

        scheduleNextArrival();
        simulator.run();

        double closing = settings.openingHours() * 60;
        double end = Math.max(closing, simulator.now());
        List<Double> sorted = waits.stream().sorted().toList();

        return new Report(waits.size(),
                sorted.stream().mapToDouble(Double::doubleValue).average().orElse(0),
                sorted.isEmpty() ? 0 : sorted.get((int) Math.ceil(0.95 * sorted.size()) - 1),
                sorted.isEmpty() ? 0 : sorted.getLast(),
                longestQueue, busyMinutes / (end * settings.checkouts()), end - closing);
    }

    private void scheduleNextArrival() {

        double delay = exponential(60 / settings.customersPerHour());

        // Nobody can enter after closing time, but waiting customers are served.
        if (simulator.now() + delay < settings.openingHours() * 60) {
            simulator.schedule(delay, this::arrive);
        }
    }

    private void arrive() {

        Customer customer = new Customer(simulator.now(), exponential(settings.averageServiceMinutes()));
        int queue = chooseQueue();

        queues.get(queue).addLast(customer);
        scheduleNextArrival();

        if (settings.policy() == QueuePolicy.SINGLE_QUEUE) {
            for (int checkout = 0; checkout < busy.length; checkout++) {
                serveNext(checkout);
            }
        } else {
            serveNext(queue);
        }

        longestQueue = Math.max(longestQueue, queues.get(queue).size());
    }

    private int chooseQueue() {

        return switch (settings.policy()) {
            case SINGLE_QUEUE -> 0;
            case RANDOM_QUEUE -> choiceRandom.nextInt(queues.size());
            case SHORTEST_QUEUE -> {
                int best = 0;
                for (int i = 1; i < queues.size(); i++) {
                    if (peopleAt(i) < peopleAt(best)) {
                        best = i;
                    }
                }
                yield best;
            }
        };
    }

    // The customer who is being served also counts.
    private int peopleAt(int checkout) {
        return queues.get(checkout).size() + (busy[checkout] ? 1 : 0);
    }

    // Start serving if the checkout is free and somebody is waiting.
    private void serveNext(int checkout) {

        Deque<Customer> queue = queues.get(settings.policy() == QueuePolicy.SINGLE_QUEUE ? 0 : checkout);

        if (busy[checkout] || queue.isEmpty()) {
            return;
        }

        Customer customer = queue.removeFirst();
        busy[checkout] = true;
        waits.add(simulator.now() - customer.arrival());
        busyMinutes += customer.serviceTime();

        simulator.schedule(customer.serviceTime(), () -> {
            busy[checkout] = false;
            serveNext(checkout);
        });
    }

    // Random times between independent events follow the exponential
    // distribution: short times are common and long times are rare.
    private double exponential(double average) {
        return -average * Math.log(1 - customerRandom.nextDouble());
    }
}
