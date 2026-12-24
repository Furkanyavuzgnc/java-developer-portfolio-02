// 053-PrimeSieve.java
// Author: Furkan Yavuz Genç
// Description: Finds all primes up to a limit with the Sieve of
// Eratosthenes and answers questions about them.

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

public class PrimeSieve {

    private final int limit;

    // Bit n is set when n is composite. A BitSet needs only one bit per number.
    private final BitSet composite;

    public PrimeSieve(int limit) {

        if (limit < 2) {
            throw new IllegalArgumentException("The limit must be at least 2.");
        }

        this.limit = limit;
        this.composite = new BitSet(limit + 1);

        // 0 and 1 are not prime.
        composite.set(0, 2);

        // Every composite number has a prime factor that is not larger than
        // its square root, so larger numbers do not need to be processed.
        for (int number = 2; (long) number * number <= limit; number++) {

            if (!composite.get(number)) {

                // Smaller multiples were already crossed out by smaller primes.
                // The counter is long, because an int could overflow near the limit.
                for (long multiple = (long) number * number; multiple <= limit; multiple += number) {
                    composite.set((int) multiple);
                }
            }
        }
    }

    public int limit() {
        return limit;
    }

    public boolean isPrime(int number) {

        if (number > limit) {
            throw new IllegalArgumentException(number + " is above the sieve limit " + limit + ".");
        }

        return number >= 2 && !composite.get(number);
    }

    // Return the first prime that is greater than the number, or -1.
    public int nextPrime(int number) {

        int next = composite.nextClearBit(Math.max(number + 1, 2));
        return next <= limit ? next : -1;
    }

    // Return all primes between two numbers, both included.
    public List<Integer> primesBetween(int start, int end) {

        List<Integer> primes = new ArrayList<>();
        int last = Math.min(end, limit);

        for (int prime = nextPrime(start - 1); prime != -1 && prime <= last; prime = nextPrime(prime)) {
            primes.add(prime);
        }

        return primes;
    }

    // Count the primes from 2 up to the given number.
    public int countUpTo(int number) {

        int end = Math.min(number, limit) + 1;
        return end - composite.get(0, end).cardinality();
    }

    // Twin primes are two primes with a difference of 2, such as 11 and 13.
    public List<TwinPrime> twinPrimesUpTo(int number) {

        List<TwinPrime> twins = new ArrayList<>();
        int previous = 2;

        for (int prime : primesBetween(3, number)) {

            if (prime - previous == 2) {
                twins.add(new TwinPrime(previous, prime));
            }

            previous = prime;
        }

        return twins;
    }
}
