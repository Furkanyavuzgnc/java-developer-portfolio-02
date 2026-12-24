// 136-EvolutionRunner.java
// Author: Furkan Yavuz Genç
// Description: Runs the evolution in an own thread, so the window never
// freezes.

package ui;

import tsp.City;
import tsp.DistanceTable;
import tsp.Evolution;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

final class EvolutionRunner {

    private static final int POPULATION = 300;
    private static final int HISTORY = 300;

    private final Random random = new Random();

    // Changed by the window, read by the evolution. New cities start a new
    // evolution.
    private volatile List<City> cities = List.of();
    private volatile double mutationRate = 0.4;
    private volatile boolean paused;

    // A new object each time. The window always sees a complete state.
    private volatile Snapshot snapshot = new Snapshot(List.of(), new int[0], 0, 0, 0, 0, List.of());

    void start() {
        Thread.ofPlatform().daemon().name("evolution").start(this::run);
    }

    private void run() {
        while (true) {
            List<City> current = cities;
            if (current.isEmpty()) {
                snapshot = new Snapshot(current, new int[0], 0, 0, 0, 0, List.of());
                pause();
            } else {
                evolve(current);
            }
        }
    }

    // Ends when the user changes the cities.
    private void evolve(List<City> current) {

        DistanceTable distances = new DistanceTable(current);
        double simple = distances.length(distances.nearestNeighborTour());
        Evolution evolution = new Evolution(distances, POPULATION, mutationRate, random);
        List<Double> history = new ArrayList<>();

        while (current == cities) {

            // Old values are thinned out, so the chart always shows everything.
            if (evolution.generation() % step(evolution.generation()) == 0) {
                history.add(evolution.bestLength());
                if (history.size() > HISTORY) {
                    List<Double> thinned = new ArrayList<>();
                    for (int i = 0; i < history.size(); i += 2) {
                        thinned.add(history.get(i));
                    }
                    history = thinned;
                }
            }

            snapshot = new Snapshot(current, evolution.bestTour(), evolution.generation(), evolution.bestLength(),
                    evolution.averageLength(), simple, List.copyOf(history));

            // Slow at the beginning, because the most interesting things
            // happen there.
            if (paused || evolution.generation() < 200) {
                pause();
            }
            if (!paused) {
                evolution.setMutationRate(mutationRate);
                evolution.nextGeneration();
            }
        }
    }

    private static int step(int generation) {
        int step = 1;
        while (generation > HISTORY * step) {
            step *= 2;
        }
        return step;
    }

    private static void pause() {
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    Snapshot snapshot() {
        return snapshot;
    }

    void setCities(List<City> newCities) {
        cities = List.copyOf(newCities);
    }

    void setMutationRate(double value) {
        mutationRate = value;
    }

    void setPaused(boolean value) {
        paused = value;
    }
}
