// 128-Check.java
// Author: Furkan Yavuz Genç
// Description: Assertions with helpful messages.

package minitest;

import java.lang.reflect.Array;
import java.util.Objects;

public final class Check {

    @FunctionalInterface
    public interface Action {
        void run() throws Throwable;
    }

    private Check() {
    }

    // A failed check is an AssertionError. All other exceptions are problems
    // that nobody expected, and the report distinguishes both.
    public static void fail(String message) {
        throw new AssertionError(message);
    }

    public static void isTrue(boolean condition, String message) {
        if (!condition) {
            fail(message);
        }
    }

    public static void equal(Object expected, Object actual) {

        // deepEquals also compares the content of arrays.
        if (!Objects.deepEquals(expected, actual)) {

            String first = describe(expected);
            String second = describe(actual);

            // 1 and 1L look the same but are different objects.
            if (first.equals(second)) {
                first += " (" + expected.getClass().getSimpleName() + ")";
                second += " (" + actual.getClass().getSimpleName() + ")";
            }

            fail("expected: " + first + ", but was: " + second);
        }
    }

    // Decimal numbers are seldom exactly equal: 0.1 + 0.2 is not 0.3
    public static void close(double expected, double actual, double tolerance) {
        if (!(Math.abs(expected - actual) <= tolerance)) {
            fail("expected: " + expected + " (+/- " + tolerance + "), but was: " + actual);
        }
    }

    // Returns the exception, so that its message can be checked too.
    public static <T extends Throwable> T fails(Class<T> type, Action action) {

        try {
            action.run();
        } catch (Throwable error) {
            if (type.isInstance(error)) {
                return type.cast(error);
            }
            throw new AssertionError("expected: " + type.getSimpleName() + ", but was: " + error, error);
        }

        throw new AssertionError("expected: " + type.getSimpleName() + ", but nothing was thrown");
    }

    private static String describe(Object value) {

        if (value instanceof String text) {
            return "\"" + text + "\"";
        }
        if (value != null && value.getClass().isArray()) {
            StringBuilder result = new StringBuilder("[");
            for (int i = 0; i < Array.getLength(value); i++) {
                result.append(i > 0 ? ", " : "").append(describe(Array.get(value, i)));
            }
            return result.append("]").toString();
        }

        return String.valueOf(value);
    }
}
