// 074-Money.java
// Author: Furkan Yavuz Genç
// Description: Converts between cents and text. Whole cents avoid rounding
// errors in the database.

package expenses.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Money {

    private static final BigDecimal MAX = new BigDecimal("1000000000");

    private Money() {
    }

    public static long parse(String text) {

        BigDecimal amount;

        try {
            amount = new BigDecimal(text.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter an amount such as 12.50.");
        }

        if (amount.signum() <= 0 || amount.compareTo(MAX) > 0) {
            throw new IllegalArgumentException("The amount must be positive and not above one billion.");
        }

        try {
            // UNNECESSARY rejects amounts with more than two decimals.
            return amount.setScale(2, RoundingMode.UNNECESSARY).unscaledValue().longValueExact();
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("An amount can have at most two decimals.");
        }
    }

    public static String format(long cents) {
        return BigDecimal.valueOf(cents, 2).toPlainString();
    }
}
