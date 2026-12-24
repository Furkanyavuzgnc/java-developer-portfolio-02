// 132-CharSet.java
// Author: Furkan Yavuz Genç
// Description: A set of characters such as [a-z0-9] or \d.

package regex;

import java.util.ArrayList;
import java.util.List;

record CharSet(List<Range> ranges, boolean negated) {

    record Range(char from, char to) {
    }

    static final CharSet DIGIT = of("09");
    static final CharSet WORD = of("azAZ09__");
    static final CharSet SPACE = of("  \t\r");

    // Every pair of characters is a range. "\t\r" also contains \n and \f.
    private static CharSet of(String pairs) {
        List<Range> ranges = new ArrayList<>();
        for (int i = 0; i < pairs.length(); i += 2) {
            ranges.add(new Range(pairs.charAt(i), pairs.charAt(i + 1)));
        }
        return new CharSet(List.copyOf(ranges), false);
    }

    static CharSet of(char c) {
        return new CharSet(List.of(new Range(c, c)), false);
    }

    boolean contains(char c) {
        for (Range range : ranges) {
            if (c >= range.from && c <= range.to) {
                return !negated;
            }
        }
        return negated;
    }

    // Everything that is not part of this set, as normal ranges.
    CharSet inverted() {

        List<Range> result = new ArrayList<>();
        int next = 0;

        for (Range range : ranges.stream().sorted((a, b) -> Character.compare(a.from, b.from)).toList()) {
            if (range.from > next) {
                result.add(new Range((char) next, (char) (range.from - 1)));
            }
            next = Math.max(next, range.to + 1);
        }
        if (next <= Character.MAX_VALUE) {
            result.add(new Range((char) next, Character.MAX_VALUE));
        }

        return new CharSet(List.copyOf(result), false);
    }

    @Override
    public String toString() {

        if (!negated && ranges.size() == 1 && ranges.getFirst().from == ranges.getFirst().to) {
            return "'" + printable(ranges.getFirst().from) + "'";
        }

        StringBuilder text = new StringBuilder(negated ? "[^" : "[");
        for (Range range : ranges) {
            text.append(printable(range.from));
            if (range.from != range.to) {
                text.append('-').append(printable(range.to));
            }
        }
        return text.append(']').toString();
    }

    private static String printable(char c) {
        return c > 32 && c < 127 ? String.valueOf(c) : String.format("\\u%04x", (int) c);
    }
}
