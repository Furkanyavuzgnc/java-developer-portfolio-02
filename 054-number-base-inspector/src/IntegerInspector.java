// 054-IntegerInspector.java
// Author: Furkan Yavuz Genç
// Description: Shows how whole numbers are stored as two's complement bits
// and how bitwise operations work.

public class IntegerInspector {

    // Return the lowest bits of a value as text, grouped by four.
    public static String bits(long value, int width) {

        StringBuilder text = new StringBuilder();

        for (int position = width - 1; position >= 0; position--) {

            // Move the wanted bit to the right end and hide all others.
            text.append((value >>> position) & 1);

            if (position % 4 == 0 && position > 0) {
                text.append(' ');
            }
        }

        return text.toString();
    }

    public static boolean fits(long value, int width) {

        // 64 bits can store every long value.
        if (width == 64) {
            return true;
        }

        long max = (1L << (width - 1)) - 1;
        long min = -(1L << (width - 1));
        return value >= min && value <= max;
    }

    // Print a value in all common sizes that are large enough for it.
    public static void printTwosComplement(long value) {

        System.out.println();

        for (int width : new int[]{8, 16, 32, 64}) {

            if (fits(value, width)) {
                System.out.printf("%2d bits: %s%n", width, bits(value, width));
            } else {
                System.out.printf("%2d bits: overflow, the value would become %d%n",
                        width, wrap(value, width));
            }
        }

        System.out.println("Set bits in 64-bit form: " + countSetBits(value));

        // A negative number is stored as: invert the positive bits, then add 1.
        if (value < 0 && fits(value, 8)) {
            System.out.println("\nHow " + value + " is built in 8 bits:");
            System.out.println("  positive value: " + bits(-value, 8));
            System.out.println("  inverted bits : " + bits(~-value, 8));
            System.out.println("  plus one      : " + bits(value, 8));
        }
    }

    // Keep only the lowest bits and repeat the sign bit to the left.
    static long wrap(long value, int width) {
        int unused = 64 - width;
        return value << unused >> unused;
    }

    // Each step n & (n - 1) removes the lowest set bit.
    static int countSetBits(long value) {

        int count = 0;

        while (value != 0) {
            value &= value - 1;
            count++;
        }

        return count;
    }

    // Print the results of all bitwise operations for two 32-bit values.
    public static void printOperations(int a, int b) {

        System.out.println();
        printRow("a", a);
        printRow("b", b);
        System.out.println("-".repeat(64));
        printRow("a & b", a & b);
        printRow("a | b", a | b);
        printRow("a ^ b", a ^ b);
        printRow("~a", ~a);
        printRow("a << 1", a << 1);
        printRow("a >> 1", a >> 1);
        printRow("a >>> 1", a >>> 1);
    }

    private static void printRow(String name, int value) {
        System.out.printf("%-8s %s  %d%n", name, bits(value, 32), value);
    }
}
