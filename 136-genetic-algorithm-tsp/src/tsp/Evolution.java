// 136-Evolution.java
// Author: Furkan Yavuz Genç
// Description: The genetic algorithm: selection, crossover and mutation,
// again and again.

package tsp;

import java.util.Arrays;
import java.util.Random;

/*
 * With 50 cities there are about 3 * 10^62 different tours. The algorithm looks
 * only at a tiny part of them, but good tours have more children than bad ones.
 */
public final class Evolution {

    // The best tours survive without changes, so the result never gets worse.
    private static final int ELITE = 2;

    // More participants: only the best get children, but the population becomes
    // uniform faster.
    private static final int TOURNAMENT = 4;

    private final DistanceTable distances;
    private final Random random;
    private Tour[] population;
    private int generation;
    private volatile double mutationRate;

    public Evolution(DistanceTable distances, int populationSize, double mutationRate, Random random) {

        if (distances.size() < 1 || populationSize <= ELITE) {
            throw new IllegalArgumentException("There are not enough cities or tours.");
        }

        this.distances = distances;
        this.mutationRate = mutationRate;
        this.random = random;
        this.population = new Tour[populationSize];

        for (int i = 0; i < populationSize; i++) {
            population[i] = Tour.of(Operators.randomTour(distances.size(), random), distances);
        }

        Arrays.sort(population);
    }

    public void nextGeneration() {

        Tour[] next = new Tour[population.length];
        System.arraycopy(population, 0, next, 0, ELITE);

        for (int i = ELITE; i < next.length; i++) {

            int[] child = Operators.crossover(select(), select(), random);

            if (random.nextDouble() < mutationRate) {
                Operators.mutate(child, random);
            }

            next[i] = Tour.of(child, distances);
        }

        Arrays.sort(next);
        population = next;
        generation++;
    }

    // Tournament: choose some at random, the best one wins. The population is
    // sorted, so the smallest index is the best tour.
    private int[] select() {
        int best = population.length;
        for (int i = 0; i < TOURNAMENT; i++) {
            best = Math.min(best, random.nextInt(population.length));
        }
        return population[best].order();
    }

    public void setMutationRate(double value) {
        mutationRate = value;
    }

    public int generation() {
        return generation;
    }

    public int[] bestTour() {
        return population[0].order().clone();
    }

    public double bestLength() {
        return population[0].length();
    }

    public double averageLength() {
        return Arrays.stream(population).mapToDouble(Tour::length).average().orElseThrow();
    }
}
