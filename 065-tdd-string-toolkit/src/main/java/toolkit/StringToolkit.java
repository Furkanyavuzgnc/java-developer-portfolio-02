// 065-StringToolkit.java
// Author: Furkan Yavuz Genç
// Description: A small library of text helpers. Every method was written
// after its tests, following the red, green, refactor cycle.

package toolkit;

import java.text.Normalizer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class StringToolkit {

    private StringToolkit() {
    }

    // "Hello, World!" -> "hello-world", useful for readable web addresses.
    public static String slugify(String text) {

        // The Turkish dotless i has no accent to remove, so it is replaced directly.
        String replaced = requireText(text).replace('ı', 'i');

        // NFD splits "é" into "e" and an accent, which is removed afterwards.
        return Normalizer.normalize(replaced, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
    }

    // "user_first name" -> "userFirstName"
    public static String toCamelCase(String text) {

        StringBuilder result = new StringBuilder();

        for (String word : splitWords(text)) {
            result.append(result.isEmpty() ? word : capitalize(word));
        }

        return result.toString();
    }

    // "userFirstName" -> "user_first_name"
    public static String toSnakeCase(String text) {
        return String.join("_", splitWords(text));
    }

    // Split at spaces, symbols and changes from lower to upper case.
    private static List<String> splitWords(String text) {

        String spaced = requireText(text)
                .replaceAll("([a-z0-9])([A-Z])", "$1 $2")
                .replaceAll("([A-Z]+)([A-Z][a-z])", "$1 $2");

        List<String> words = new ArrayList<>();

        for (String word : spaced.split("[^\\p{L}\\p{N}]+")) {
            if (!word.isEmpty()) {
                words.add(word.toLowerCase(Locale.ROOT));
            }
        }

        return words;
    }

    // Change only the first letter to upper case.
    public static String capitalize(String text) {

        if (requireText(text).isEmpty()) {
            return text;
        }

        return text.substring(0, 1).toUpperCase(Locale.ROOT) + text.substring(1);
    }

    // Shorten a text at a word boundary and add "...".
    public static String truncate(String text, int maxLength) {

        if (maxLength < 4) {
            throw new IllegalArgumentException("The maximum length must be at least 4.");
        }

        if (requireText(text).length() <= maxLength) {
            return text;
        }

        String cut = text.substring(0, maxLength - 3);
        boolean insideWord = text.charAt(cut.length()) != ' ';
        int lastSpace = cut.lastIndexOf(' ');

        // Do not cut in the middle of a word, unless there is only one word.
        if (insideWord && lastSpace > 0) {
            cut = cut.substring(0, lastSpace);
        }

        return cut.stripTrailing() + "...";
    }

    // Break a text into lines that are not longer than the given width.
    public static List<String> wrap(String text, int width) {

        if (width < 1) {
            throw new IllegalArgumentException("The width must be positive.");
        }

        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();

        for (String word : requireText(text).strip().split("\\s+")) {

            // A word that is longer than a line must be split.
            while (word.length() > width) {

                if (!line.isEmpty()) {
                    lines.add(line.toString());
                    line.setLength(0);
                }

                lines.add(word.substring(0, width));
                word = word.substring(width);
            }

            if (word.isEmpty()) {
                continue;
            }

            if (!line.isEmpty() && line.length() + 1 + word.length() > width) {
                lines.add(line.toString());
                line.setLength(0);
            }

            line.append(line.isEmpty() ? "" : " ").append(word);
        }

        if (!line.isEmpty()) {
            lines.add(line.toString());
        }

        return lines;
    }

    // Ignore case, spaces and punctuation: "Was it a car?" style sentences.
    public static boolean isPalindrome(String text) {

        String letters = requireText(text).toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
        int left = 0;
        int right = letters.length() - 1;

        while (left < right) {
            if (letters.charAt(left++) != letters.charAt(right--)) {
                return false;
            }
        }

        return true;
    }

    // Check that every bracket is closed in the correct order.
    public static boolean hasBalancedBrackets(String text) {

        Deque<Character> expected = new ArrayDeque<>();

        for (char symbol : requireText(text).toCharArray()) {
            switch (symbol) {
                case '(' -> expected.push(')');
                case '[' -> expected.push(']');
                case '{' -> expected.push('}');
                case ')', ']', '}' -> {
                    if (expected.isEmpty() || expected.pop() != symbol) {
                        return false;
                    }
                }
                default -> { }
            }
        }

        return expected.isEmpty();
    }

    // Hide the middle of a value: "4111222233334444" -> "************4444"
    public static String mask(String text, int visible) {

        if (visible < 0) {
            throw new IllegalArgumentException("The visible length cannot be negative.");
        }

        int hidden = Math.max(0, requireText(text).length() - visible);
        return "*".repeat(hidden) + text.substring(hidden);
    }

    private static String requireText(String text) {
        return Objects.requireNonNull(text, "text must not be null");
    }
}
