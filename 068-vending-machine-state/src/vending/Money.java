// 068-Money.java
// Author: Furkan Yavuz Genç
// Description: Formats cents as a price. Whole cents avoid the rounding
// errors of decimal numbers.

package vending;

public final class Money {

    private Money() {
    }

    public static String format(int cents) {
        return cents / 100 + "." + String.format("%02d", cents % 100);
    }
}
