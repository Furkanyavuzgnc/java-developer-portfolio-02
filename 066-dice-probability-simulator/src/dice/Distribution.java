// 066-Distribution.java
// Author: Furkan Yavuz Genç
// Description: The probability of every possible total, together with the
// mean and the standard deviation.

package dice;

import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

public class Distribution {

    private final NavigableMap<Integer, Double> probabilities = new TreeMap<>();

    public void add(int total, double probability) {
        probabilities.merge(total, probability, Double::sum);
    }

    public NavigableMap<Integer, Double> probabilities() {
        return probabilities;
    }

    public double probability(int total) {
        return probabilities.getOrDefault(total, 0.0);
    }

    // The chance of rolling at least this total.
    public double atLeast(int total) {
        return probabilities.tailMap(total, true).values().stream()
                .mapToDouble(Double::doubleValue).sum();
    }

    public double mean() {

        double mean = 0;

        for (Map.Entry<Integer, Double> entry : probabilities.entrySet()) {
            mean += entry.getKey() * entry.getValue();
        }

        return mean;
    }

    // The standard deviation tells how far results usually are from the mean.
    public double standardDeviation() {

        double mean = mean();
        double variance = 0;

        for (Map.Entry<Integer, Double> entry : probabilities.entrySet()) {
            double distance = entry.getKey() - mean;
            variance += distance * distance * entry.getValue();
        }

        return Math.sqrt(variance);
    }
}
