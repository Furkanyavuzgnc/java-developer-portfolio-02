// 088-Rules.java
// Author: Furkan Yavuz Genç
// Description: A collection of ready-made rules for text, numbers and lists.

package validation;

import java.util.Collection;
import java.util.Objects;
import java.util.regex.Pattern;

public final class Rules {

    // This is a simple check. Only sending an email proves that it exists.
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s.]+(\\.[^@\\s.]+)+");

    private Rules() {
    }

    public static <T> Rule<T> required() {
        return Rule.of(Objects::nonNull, "is required");
    }

    public static Rule<String> notBlank() {
        return Rule.of(text -> text != null && !text.isBlank(), "is required");
    }

    public static Rule<String> length(int min, int max) {
        return Rule.of(text -> text.length() >= min && text.length() <= max,
                "must have " + min + " to " + max + " characters");
    }

    public static Rule<String> matches(String regex, String message) {
        Pattern pattern = Pattern.compile(regex);
        return Rule.of(text -> pattern.matcher(text).matches(), message);
    }

    public static Rule<String> email() {
        return Rule.of(text -> EMAIL.matcher(text).matches(), "is not a valid email address");
    }

    public static <N extends Comparable<N>> Rule<N> between(N min, N max) {
        return Rule.of(number -> number.compareTo(min) >= 0 && number.compareTo(max) <= 0,
                "must be between " + min + " and " + max);
    }

    public static <C extends Collection<?>> Rule<C> notEmpty() {
        return Rule.of(collection -> collection != null && !collection.isEmpty(), "must not be empty");
    }
}
