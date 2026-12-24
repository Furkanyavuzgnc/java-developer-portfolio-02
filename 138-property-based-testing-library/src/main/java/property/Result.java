// 138-Result.java
// Author: Furkan Yavuz Genç
// Description: The result of testing a property.

package property;

public sealed interface Result<T> {

    record Passed<T>(int runs) implements Result<T> {
    }

    // original: the first value that failed. smallest: the simplest one.
    record Failed<T>(int run, long seed, T original, T smallest, int shrinkSteps, Throwable error)
            implements Result<T> {

        public String describe() {
            return "The property is wrong for: " + smallest
                    + "\n  reason:   " + error
                    + "\n  found as: " + original + " (test " + run + ", " + shrinkSteps + " steps to simplify)"
                    + "\n  repeat with seed " + seed;
        }
    }
}
