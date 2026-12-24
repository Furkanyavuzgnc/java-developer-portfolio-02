// 053-SieveDemo.java
// Author: Furkan Yavuz Genç
// Description: Shows how the sieve works step by step on a small grid
// and compares its speed with simple trial division.

import java.util.Locale;

public class SieveDemo {

    private static final int COLUMNS = 10;

    // Print the grid after each prime has crossed out its multiples.
    public static void printSteps(int limit) {

        boolean[] crossedOut = new boolean[limit + 1];

        for (int number = 2; number * number <= limit; number++) {

            if (crossedOut[number]) {
                continue;
            }

            int count = 0;

            for (int multiple = number * number; multiple <= limit; multiple += number) {
                if (!crossedOut[multiple]) {
                    crossedOut[multiple] = true;
                    count++;
                }
            }

            System.out.println("\nPrime " + number + " crosses out " + count
                    + " new numbers, starting from " + number * number + ":");
            printGrid(crossedOut);
        }

        System.out.println("\nThe next prime squared is above " + limit
                + ", so all remaining numbers are prime.");
    }

    // Crossed out numbers are shown as dots.
    private static void printGrid(boolean[] crossedOut) {

        for (int number = 1; number < crossedOut.length; number++) {

            boolean hidden = number == 1 || crossedOut[number];
            System.out.printf("%5s", hidden ? "." : number);

            if (number % COLUMNS == 0 || number == crossedOut.length - 1) {
                System.out.println();
            }
        }
    }

    // Count primes with both methods and measure the time.
    public static void compareSpeed(int[] limits) {

        // Run both methods once so that the JVM can optimize them first.
        countByTrialDivision(200_000);
        new PrimeSieve(200_000);

        System.out.printf("%n%12s %10s %12s %18s%n",
                "Limit", "Primes", "Sieve (ms)", "Trial division (ms)");

        for (int limit : limits) {

            long start = System.nanoTime();
            int sieveCount = new PrimeSieve(limit).countUpTo(limit);
            double sieveTime = (System.nanoTime() - start) / 1_000_000.0;

            start = System.nanoTime();
            int trialCount = countByTrialDivision(limit);
            double trialTime = (System.nanoTime() - start) / 1_000_000.0;

            if (sieveCount != trialCount) {
                throw new IllegalStateException("The two methods found different results.");
            }

            System.out.printf(Locale.ROOT, "%12d %10d %12.2f %18.2f%n",
                    limit, sieveCount, sieveTime, trialTime);
        }
    }

    // The simple method: test every number separately.
    private static int countByTrialDivision(int limit) {

        int count = 0;

        for (int number = 2; number <= limit; number++) {

            boolean prime = true;

            for (int divisor = 2; (long) divisor * divisor <= number; divisor++) {
                if (number % divisor == 0) {
                    prime = false;
                    break;
                }
            }

            if (prime) {
                count++;
            }
        }

        return count;
    }
}
