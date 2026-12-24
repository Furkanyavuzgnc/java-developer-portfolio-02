// 138-Property.java
// Author: Furkan Yavuz Genç
// Description: A rule that must be true for all values.

package property;

import java.util.Iterator;
import java.util.Random;
import java.util.function.Predicate;

/*
 * Normal tests check some examples that the author had in mind. A property is a
 * rule such as "sorting twice is the same as sorting once". The computer looks
 * for a value that breaks the rule, and then for the simplest one.
 */
public final class Property<T> {

    // Any exception is a failure, also a failed assertion.
    @FunctionalInterface
    public interface Check<T> {
        void test(T value) throws Throwable;
    }

    // Protects against properties that become slower and slower.
    private static final int MAX_ATTEMPTS = 20_000;

    private final Generator<T> generator;
    private final Check<T> check;
    private final int runs;
    private final long seed;

    private Property(Generator<T> generator, Check<T> check, int runs, long seed) {
        this.generator = generator;
        this.check = check;
        this.runs = runs;
        this.seed = seed;
    }

    public static <T> Property<T> forAll(Generator<T> generator, Predicate<? super T> rule) {
        return check(generator, value -> {
            if (!rule.test(value)) {
                throw new AssertionError("the result was false");
            }
        });
    }

    public static <T> Property<T> check(Generator<T> generator, Check<T> check) {
        return new Property<>(generator, check, 200, new Random().nextLong());
    }

    public Property<T> runs(int count) {
        return new Property<>(generator, check, count, seed);
    }

    // With the same seed, exactly the same values are created again.
    public Property<T> seed(long value) {
        return new Property<>(generator, check, runs, value);
    }

    public Result<T> run() {

        Random random = new Random(seed);

        for (int run = 1; run <= runs; run++) {

            int size = 1 + (int) ((run - 1) * 99L / Math.max(1, runs - 1));
            Shrinkable<T> candidate = generator.generate(random, size);
            Throwable error = failure(candidate.value());

            if (error != null) {
                return simplify(candidate, error, run);
            }
        }

        return new Result.Passed<>(runs);
    }

    // For unit tests: throws an AssertionError if the property is wrong.
    public void verify() {
        if (run() instanceof Result.Failed<T> failed) {
            throw new AssertionError(failed.describe(), failed.error());
        }
    }

    // Take the first simpler value that also fails, and start again from there.
    private Result<T> simplify(Shrinkable<T> start, Throwable firstError, int run) {

        Shrinkable<T> current = start;
        Throwable error = firstError;
        int steps = 0;
        int attempts = 0;
        boolean found = true;

        while (found && attempts < MAX_ATTEMPTS) {

            found = false;
            Iterator<Shrinkable<T>> candidates = current.simpler().get().iterator();

            while (candidates.hasNext() && attempts < MAX_ATTEMPTS) {

                Shrinkable<T> candidate = candidates.next();
                Throwable candidateError = failure(candidate.value());
                attempts++;

                // Another kind of error could be another mistake, and the
                // original one would never be reported.
                if (candidateError != null && candidateError.getClass() == firstError.getClass()) {
                    current = candidate;
                    error = candidateError;
                    steps++;
                    found = true;
                    break;
                }
            }
        }

        return new Result.Failed<>(run, seed, start.value(), current.value(), steps, error);
    }

    private Throwable failure(T value) {
        try {
            check.test(value);
            return null;
        } catch (VirtualMachineError e) {
            // Endless recursion is a mistake in the tested code. When the
            // memory is full, it makes no sense to go on.
            if (e instanceof StackOverflowError) {
                return e;
            }
            throw e;
        } catch (Throwable e) {
            return e;
        }
    }
}
