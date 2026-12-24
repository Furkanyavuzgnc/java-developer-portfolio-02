// 051-RomanNumeralConverter.java
// Author: Furkan Yavuz Genç
// Description: Converts numbers between 1 and 3999 to Roman numerals
// and parses Roman numerals back to numbers with strict validation.

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RomanNumeralConverter {

    public static final int MIN_VALUE = 1;
    public static final int MAX_VALUE = 3999;

    // Symbols ordered from largest to smallest, including the subtractive pairs.
    // LinkedHashMap keeps this order, which the greedy algorithm depends on.
    private static final Map<String, Integer> SYMBOLS = new LinkedHashMap<>();

    static {
        SYMBOLS.put("M", 1000);
        SYMBOLS.put("CM", 900);
        SYMBOLS.put("D", 500);
        SYMBOLS.put("CD", 400);
        SYMBOLS.put("C", 100);
        SYMBOLS.put("XC", 90);
        SYMBOLS.put("L", 50);
        SYMBOLS.put("XL", 40);
        SYMBOLS.put("X", 10);
        SYMBOLS.put("IX", 9);
        SYMBOLS.put("V", 5);
        SYMBOLS.put("IV", 4);
        SYMBOLS.put("I", 1);
    }

    // Convert a number to its standard Roman numeral.
    public String toRoman(int number) {

        StringBuilder roman = new StringBuilder();

        for (ConversionStep step : explain(number)) {
            roman.append(step.symbol());
        }

        return roman.toString();
    }

    // Return every step of the greedy conversion: always take the
    // largest symbol that still fits into the remaining value.
    public List<ConversionStep> explain(int number) {

        if (number < MIN_VALUE || number > MAX_VALUE) {
            throw new IllegalArgumentException(
                    "Number must be between " + MIN_VALUE + " and " + MAX_VALUE + ".");
        }

        List<ConversionStep> steps = new ArrayList<>();
        int remaining = number;

        for (Map.Entry<String, Integer> entry : SYMBOLS.entrySet()) {

            while (remaining >= entry.getValue()) {
                remaining -= entry.getValue();
                steps.add(new ConversionStep(entry.getKey(), entry.getValue(), remaining));
            }
        }

        return steps;
    }

    // Convert a Roman numeral to a number. Lowercase input is accepted.
    public int toNumber(String text) {

        // Locale.ROOT is important: with a Turkish locale "i" would become "İ".
        String roman = text.trim().toUpperCase(Locale.ROOT);

        if (roman.isEmpty()) {
            throw new IllegalArgumentException("Roman numeral cannot be empty.");
        }

        checkCharacters(roman);
        checkRepetitions(roman);

        int total = addSymbols(roman);

        // A valid numeral must be identical to the standard form of its value.
        // This catches the remaining mistakes, such as IC, IIX or VIV.
        if (total > MAX_VALUE) {
            throw new IllegalArgumentException(
                    roman + " is not a valid Roman numeral (value is above " + MAX_VALUE + ").");
        }

        String standardForm = toRoman(total);

        if (!standardForm.equals(roman)) {
            throw new IllegalArgumentException(
                    roman + " is not in standard form. Did you mean " + standardForm
                            + " (" + total + ")?");
        }

        return total;
    }

    // Add symbol values. A smaller symbol before a larger one is subtracted.
    private int addSymbols(String roman) {

        int total = 0;

        for (int i = 0; i < roman.length(); i++) {

            int current = valueOf(roman.charAt(i));
            int next = i + 1 < roman.length() ? valueOf(roman.charAt(i + 1)) : 0;

            total += current < next ? -current : current;
        }

        return total;
    }

    private void checkCharacters(String roman) {

        for (int i = 0; i < roman.length(); i++) {

            if (!SYMBOLS.containsKey(String.valueOf(roman.charAt(i)))) {
                throw new IllegalArgumentException(
                        "Invalid character '" + roman.charAt(i) + "' at position " + (i + 1)
                                + ". Use only I, V, X, L, C, D and M.");
            }
        }
    }

    // I, X, C and M may repeat up to three times; V, L and D may not repeat.
    private void checkRepetitions(String roman) {

        int count = 1;

        for (int i = 1; i < roman.length(); i++) {

            char symbol = roman.charAt(i);
            count = symbol == roman.charAt(i - 1) ? count + 1 : 1;

            int limit = "VLD".indexOf(symbol) >= 0 ? 1 : 3;

            if (count > limit) {
                throw new IllegalArgumentException(
                        "'" + symbol + "' cannot appear more than " + limit
                                + (limit == 1 ? " time" : " times") + " in a row.");
            }
        }
    }

    private int valueOf(char symbol) {
        return SYMBOLS.get(String.valueOf(symbol));
    }
}
