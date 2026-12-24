// 066-ProbabilityCalculator.java
// Author: Furkan Yavuz Genç
// Description: Finds probabilities in two ways: exactly with mathematics and
// approximately with a Monte Carlo simulation.

package dice;

import java.util.Random;

public final class ProbabilityCalculator {

    private static final long MAX_COMBINATIONS = 5_000_000;

    private ProbabilityCalculator() {
    }

    // Monte Carlo: roll many times and count how often each total appears.
    public static Distribution simulate(DiceExpression dice, int rolls, Random random) {

        Distribution distribution = new Distribution();
        int[] counts = new int[dice.max() - dice.min() + 1];

        for (int i = 0; i < rolls; i++) {
            counts[dice.roll(random) - dice.min()]++;
        }

        for (int i = 0; i < counts.length; i++) {
            if (counts[i] > 0) {
                distribution.add(dice.min() + i, (double) counts[i] / rolls);
            }
        }

        return distribution;
    }

    public static Distribution exact(DiceExpression dice) {
        return dice.keep() == dice.count() ? addDiceOneByOne(dice) : tryAllCombinations(dice);
    }

    // Dynamic programming: the probabilities for n dice follow
    // from the probabilities for n - 1 dice.
    private static Distribution addDiceOneByOne(DiceExpression dice) {

        double[] current = {1.0};

        for (int die = 0; die < dice.count(); die++) {

            double[] next = new double[current.length + dice.sides()];

            for (int total = 0; total < current.length; total++) {
                for (int side = 1; side <= dice.sides(); side++) {
                    next[total + side] += current[total] / dice.sides();
                }
            }

            current = next;
        }

        Distribution distribution = new Distribution();

        for (int total = dice.count(); total < current.length; total++) {
            distribution.add(total + dice.bonus(), current[total]);
        }

        return distribution;
    }

    // Keeping the best dice depends on all rolls, so every combination is needed.
    private static Distribution tryAllCombinations(DiceExpression dice) {

        double combinations = Math.pow(dice.sides(), dice.count());

        if (combinations > MAX_COMBINATIONS) {
            throw new UnsupportedOperationException(
                    "There are too many combinations for an exact result.");
        }

        int[] counts = new int[dice.max() - dice.min() + 1];
        tryDie(dice, new int[dice.count()], 0, counts);

        Distribution distribution = new Distribution();

        for (int i = 0; i < counts.length; i++) {
            distribution.add(dice.min() + i, counts[i] / combinations);
        }

        return distribution;
    }

    private static void tryDie(DiceExpression dice, int[] rolls, int die, int[] counts) {

        if (die == rolls.length) {
            // total() may sort the array, so it gets a copy.
            counts[dice.total(rolls.clone()) - dice.min()]++;
            return;
        }

        for (int side = 1; side <= dice.sides(); side++) {
            rolls[die] = side;
            tryDie(dice, rolls, die + 1, counts);
        }
    }
}
