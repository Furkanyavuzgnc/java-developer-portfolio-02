// 122-SortOptions.java
// Author: Furkan Yavuz Genç
// Description: The settings of a sort.

package sorting;

import java.util.Comparator;
import java.util.Locale;

public record SortOptions(boolean numeric, boolean reverse, boolean ignoreCase, boolean unique,
                          long memoryBytes, int maxOpenFiles) {

    public SortOptions {
        if (memoryBytes < 1024 || maxOpenFiles < 2) {
            throw new IllegalArgumentException("At least 1 KB of memory and 2 open files are required.");
        }
        if (numeric && ignoreCase) {
            throw new IllegalArgumentException("Numbers have no upper or lower case.");
        }
    }

    public Comparator<Line> comparator() {

        Comparator<Line> comparator = numeric ? Comparator.comparingDouble(Line::number)
                : Comparator.comparing(Line::key);

        return reverse ? comparator.reversed() : comparator;
    }

    // Prepare a line for sorting, so that the key is calculated only once.
    Line parse(String text) {

        if (numeric) {
            return new Line(text, text, parseNumber(text));
        }

        // Not String.CASE_INSENSITIVE_ORDER: "unique" needs the same key too.
        return new Line(text, ignoreCase ? text.toLowerCase(Locale.ROOT) : text, 0);
    }

    // Lines without a number are placed at the beginning, like in Unix sort.
    private static double parseNumber(String text) {
        try {
            double number = Double.parseDouble(text.strip());
            return Double.isNaN(number) ? Double.NEGATIVE_INFINITY : number;
        } catch (NumberFormatException e) {
            return Double.NEGATIVE_INFINITY;
        }
    }
}
