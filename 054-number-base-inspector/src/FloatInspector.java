// 054-FloatInspector.java
// Author: Furkan Yavuz Genç
// Description: Splits decimal numbers into the sign, exponent and fraction
// bits of the IEEE 754 format and shows the exact stored value.

import java.math.BigDecimal;

public class FloatInspector {

    // The layout of an IEEE 754 type.
    private enum Format {

        FLOAT("float", 8, 23),
        DOUBLE("double", 11, 52);

        private final String title;
        private final int exponentBits;
        private final int fractionBits;

        Format(String title, int exponentBits, int fractionBits) {
            this.title = title;
            this.exponentBits = exponentBits;
            this.fractionBits = fractionBits;
        }

        private int bias() {
            return (1 << (exponentBits - 1)) - 1;
        }
    }

    public static void print(double number) {

        printParts(Format.FLOAT, Integer.toUnsignedLong(Float.floatToRawIntBits((float) number)));
        printStoredValue((float) number);

        printParts(Format.DOUBLE, Double.doubleToRawLongBits(number));
        printStoredValue(number);
    }

    private static void printParts(Format format, long bits) {

        long sign = bits >>> (format.exponentBits + format.fractionBits);
        long exponent = (bits >>> format.fractionBits) & ((1L << format.exponentBits) - 1);
        long fraction = bits & ((1L << format.fractionBits) - 1);

        System.out.println("\n" + format.title + ":");
        System.out.println("  sign     : " + sign + (sign == 1 ? " (negative)" : " (positive)"));
        System.out.println("  exponent : " + plainBits(exponent, format.exponentBits)
                + " " + describeExponent(format, exponent, fraction));
        System.out.println("  fraction : " + plainBits(fraction, format.fractionBits));
    }

    // The smallest and the largest exponent have special meanings.
    private static String describeExponent(Format format, long exponent, long fraction) {

        if (exponent == (1L << format.exponentBits) - 1) {
            return fraction == 0 ? "(infinity)" : "(not a number)";
        }

        if (exponent == 0) {
            return fraction == 0 ? "(zero)" : "(subnormal number)";
        }

        return "(" + exponent + " - " + format.bias() + " = 2^" + (exponent - format.bias()) + ")";
    }

    // BigDecimal shows the exact value, including the rounding error.
    private static void printStoredValue(double value) {

        if (Double.isFinite(value)) {
            System.out.println("  stored as: " + new BigDecimal(value).toPlainString());
        } else {
            System.out.println("  stored as: " + value);
        }
    }

    private static String plainBits(long value, int width) {
        return IntegerInspector.bits(value, width).replace(" ", "");
    }
}
