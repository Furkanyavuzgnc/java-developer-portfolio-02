// 132-Parser.java
// Author: Furkan Yavuz Genç
// Description: Converts the text of a pattern to a syntax tree (recursive
// descent).

package regex;

import regex.CharSet.Range;
import regex.Expression.Assertion;
import regex.Expression.Chars;
import regex.Expression.Choice;
import regex.Expression.Group;
import regex.Expression.Repeat;
import regex.Expression.Sequence;

import java.util.ArrayList;
import java.util.List;

/*
 * choice   = sequence { "|" sequence }
 * sequence = { repeat }
 * repeat   = atom [ "*" | "+" | "?" | "{" min [ "," [ max ] ] "}" ] [ "?" ]
 * atom     = character | "." | "[" ... "]" | "(" choice ")" | "\" ... | "^" | "$"
 */
final class Parser {

    private static final int MAX_REPEAT = 1000;
    private static final int MAX_DEPTH = 200;

    private final String pattern;
    private int position;
    private int groups;
    private int depth;

    Parser(String pattern) {
        this.pattern = pattern;
    }

    Expression parse() {
        Expression result = choice();
        if (position < pattern.length()) {
            throw error("There is no '(' for this ')'", position);
        }
        return result;
    }

    int groupCount() {
        return groups;
    }

    private Expression choice() {

        List<Expression> alternatives = new ArrayList<>(List.of(sequence()));

        while (peek('|')) {
            position++;
            alternatives.add(sequence());
        }

        return alternatives.size() == 1 ? alternatives.getFirst() : new Choice(alternatives);
    }

    private Expression sequence() {
        List<Expression> parts = new ArrayList<>();
        while (position < pattern.length() && !peek('|') && !peek(')')) {
            parts.add(repeat());
        }
        return new Sequence(parts);
    }

    private Expression repeat() {

        Expression atom = atom();

        if (position == pattern.length()) {
            return atom;
        }

        int min;
        int max;
        int start = position;

        switch (pattern.charAt(position)) {
            case '*' -> {
                min = 0;
                max = Repeat.UNLIMITED;
                position++;
            }
            case '+' -> {
                min = 1;
                max = Repeat.UNLIMITED;
                position++;
            }
            case '?' -> {
                min = 0;
                max = 1;
                position++;
            }
            case '{' -> {
                position++;
                min = number();
                max = min;
                if (peek(',')) {
                    position++;
                    max = peek('}') ? Repeat.UNLIMITED : number();
                }
                expect('}');
                if (max != Repeat.UNLIMITED && max < min) {
                    throw error("The maximum is smaller than the minimum", start);
                }
            }
            default -> {
                return atom;
            }
        }

        boolean greedy = true;

        if (peek('?')) {
            position++;
            greedy = false;
        }
        if (position < pattern.length() && "*+?{".indexOf(pattern.charAt(position)) >= 0) {
            throw error("Two repetitions follow each other", position);
        }

        return new Repeat(atom, min, max, greedy);
    }

    private int number() {

        int start = position;
        int value = 0;

        while (position < pattern.length() && CharSet.DIGIT.contains(pattern.charAt(position))) {
            value = value * 10 + pattern.charAt(position++) - '0';
            if (value > MAX_REPEAT) {
                throw error("More than " + MAX_REPEAT + " repetitions are not allowed", start);
            }
        }
        if (start == position) {
            throw error("A number is missing", start);
        }

        return value;
    }

    private Expression atom() {

        int start = position;
        char c = pattern.charAt(position++);

        return switch (c) {
            case '(' -> group(start);
            case '[' -> new Chars(set(start));
            case '.' -> new Chars(new CharSet(List.of(new Range('\n', '\n')), true));
            case '^' -> new Assertion(Assertion.Kind.START);
            case '$' -> new Assertion(Assertion.Kind.END);
            case '\\' -> escape(start);
            case '*', '+', '?', '{' -> throw error("There is nothing to repeat", start);
            default -> new Chars(CharSet.of(c));
        };
    }

    private Expression group(int start) {

        // Protects against a StackOverflowError.
        if (++depth > MAX_DEPTH) {
            throw error("Too many nested groups", start);
        }

        int number = 0;

        if (pattern.startsWith("?:", position)) {
            position += 2;
        } else if (peek('?')) {
            throw error("Only (?:...) is supported", start);
        } else {
            // Groups are counted by their opening bracket.
            number = ++groups;
        }

        Expression body = choice();

        if (!peek(')')) {
            throw error("This group is not closed", start);
        }

        position++;
        depth--;
        return new Group(number, body);
    }

    private Expression escape(int start) {

        if (peek('b') || peek('B')) {
            boolean border = pattern.charAt(position++) == 'b';
            return new Assertion(border ? Assertion.Kind.WORD_BORDER : Assertion.Kind.NO_WORD_BORDER);
        }

        return new Chars(escapedSet(start));
    }

    private CharSet escapedSet(int start) {

        if (position == pattern.length()) {
            throw error("A character is missing after '\\'", start);
        }

        char c = pattern.charAt(position++);

        return switch (c) {
            case 'd' -> CharSet.DIGIT;
            case 'D' -> CharSet.DIGIT.inverted();
            case 'w' -> CharSet.WORD;
            case 'W' -> CharSet.WORD.inverted();
            case 's' -> CharSet.SPACE;
            case 'S' -> CharSet.SPACE.inverted();
            case 'n' -> CharSet.of('\n');
            case 't' -> CharSet.of('\t');
            case 'r' -> CharSet.of('\r');
            default -> {
                // Unknown letters are errors, so they can get a meaning later.
                if (Character.isLetterOrDigit(c)) {
                    throw error("Unknown escape sequence '\\" + c + "'", start);
                }
                yield CharSet.of(c);
            }
        };
    }

    // The content of [...]
    private CharSet set(int start) {

        boolean negated = peek('^');
        position += negated ? 1 : 0;
        List<Range> ranges = new ArrayList<>();

        while (!peek(']')) {

            int first = position;
            CharSet from = setItem(start);

            // A minus sign at the end is a normal character: [a-]
            if (!peek('-') || pattern.startsWith("-]", position)) {
                ranges.addAll(from.ranges());
                continue;
            }

            position++;
            CharSet to = setItem(start);

            if (!isSingle(from) || !isSingle(to) || from.ranges().getFirst().from() > to.ranges().getFirst().to()) {
                throw error("This range is not valid", first);
            }

            ranges.add(new Range(from.ranges().getFirst().from(), to.ranges().getFirst().to()));
        }

        if (ranges.isEmpty()) {
            throw error("The set of characters is empty", start);
        }

        position++;
        return new CharSet(List.copyOf(ranges), negated);
    }

    private CharSet setItem(int start) {

        if (position == pattern.length()) {
            throw error("This set of characters is not closed", start);
        }

        char c = pattern.charAt(position++);
        return c == '\\' ? escapedSet(position - 1) : CharSet.of(c);
    }

    private static boolean isSingle(CharSet set) {
        return set.ranges().size() == 1 && set.ranges().getFirst().from() == set.ranges().getFirst().to();
    }

    private boolean peek(char c) {
        return position < pattern.length() && pattern.charAt(position) == c;
    }

    private void expect(char c) {
        if (!peek(c)) {
            throw error("'" + c + "' is missing", position);
        }
        position++;
    }

    private static RegexSyntaxException error(String message, int position) {
        return new RegexSyntaxException(message, position);
    }
}
