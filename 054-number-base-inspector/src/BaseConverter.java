// 054-BaseConverter.java
// Author: Furkan Yavuz Genç
// Description: Converts whole numbers between bases 2 and 36 with the
// repeated division method, without using the built-in conversion methods.

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

public class BaseConverter {

    private static final String DIGITS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    // One division of the conversion: value / base = quotient, remainder.
    public record DivisionStep(BigInteger value, BigInteger quotient, char digit) {
    }

    // Read text in the given base. Each digit shifts the previous result
    // one position to the left: result = result * base + digit.
    public static BigInteger parse(String text, int base) {

        checkBase(base);

        boolean negative = text.startsWith("-");
        String digits = (negative ? text.substring(1) : text).replace("_", "");

        if (digits.isEmpty()) {
            throw new IllegalArgumentException("Please enter at least one digit.");
        }

        BigInteger result = BigInteger.ZERO;

        for (char symbol : digits.toCharArray()) {

            // Character.toUpperCase does not depend on the system language.
            int digit = DIGITS.indexOf(Character.toUpperCase(symbol));

            if (digit < 0 || digit >= base) {
                throw new IllegalArgumentException(
                        "'" + symbol + "' is not a digit in base " + base + ".");
            }

            result = result.multiply(BigInteger.valueOf(base)).add(BigInteger.valueOf(digit));
        }

        return negative ? result.negate() : result;
    }

    // Write a number in the given base.
    public static String format(BigInteger number, int base) {

        StringBuilder text = new StringBuilder();

        for (DivisionStep step : explain(number, base)) {
            text.append(step.digit());
        }

        // The first remainder is the last digit, so the text must be reversed.
        text.reverse();

        return number.signum() < 0 ? "-" + text : text.toString();
    }

    // Return every division that is needed for the conversion.
    public static List<DivisionStep> explain(BigInteger number, int base) {

        checkBase(base);

        List<DivisionStep> steps = new ArrayList<>();
        BigInteger remaining = number.abs();

        do {
            BigInteger[] result = remaining.divideAndRemainder(BigInteger.valueOf(base));
            steps.add(new DivisionStep(remaining, result[0], DIGITS.charAt(result[1].intValue())));
            remaining = result[0];
        } while (remaining.signum() > 0);

        return steps;
    }

    private static void checkBase(int base) {

        if (base < 2 || base > DIGITS.length()) {
            throw new IllegalArgumentException("The base must be between 2 and 36.");
        }
    }
}
