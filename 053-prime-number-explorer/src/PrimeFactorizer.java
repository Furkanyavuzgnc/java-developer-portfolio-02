// 053-PrimeFactorizer.java
// Author: Furkan Yavuz Genç
// Description: Splits a number into its prime factors by dividing it
// only by the primes of a sieve.

import java.util.Map;
import java.util.StringJoiner;
import java.util.TreeMap;

public class PrimeFactorizer {

    private final PrimeSieve sieve;

    public PrimeFactorizer(PrimeSieve sieve) {
        this.sieve = sieve;
    }

    // The sieve knows all primes up to its limit, so every number
    // up to the square of the limit can be factorized safely.
    public long maxNumber() {
        return (long) sieve.limit() * sieve.limit();
    }

    // Return each prime factor with its exponent: 360 -> {2=3, 3=2, 5=1}.
    public Map<Long, Integer> factorize(long number) {

        if (number < 2 || number > maxNumber()) {
            throw new IllegalArgumentException(
                    "Number must be between 2 and " + maxNumber() + ".");
        }

        Map<Long, Integer> factors = new TreeMap<>();
        long remaining = number;

        for (int prime = 2;
             prime != -1 && (long) prime * prime <= remaining;
             prime = sieve.nextPrime(prime)) {

            while (remaining % prime == 0) {
                factors.merge((long) prime, 1, Integer::sum);
                remaining /= prime;
            }
        }

        // Whatever is left has no smaller factor, so it must be prime.
        if (remaining > 1) {
            factors.merge(remaining, 1, Integer::sum);
        }

        return factors;
    }

    // The divisor count is the product of all (exponent + 1) values.
    public static long countDivisors(Map<Long, Integer> factors) {

        long count = 1;

        for (int exponent : factors.values()) {
            count *= exponent + 1;
        }

        return count;
    }

    // Format factors as text, for example "2^3 x 3^2 x 5".
    public static String format(Map<Long, Integer> factors) {

        StringJoiner text = new StringJoiner(" x ");

        factors.forEach((prime, exponent) ->
                text.add(exponent == 1 ? String.valueOf(prime) : prime + "^" + exponent));

        return text.toString();
    }
}
