// 132-RegexTest.java
// Author: Furkan Yavuz Genç
// Description: Compares the engine with java.util.regex.

package regex;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegexTest {

    // All matches with all groups, as text
    private static List<String> own(String pattern, String text) {
        List<String> result = new ArrayList<>();
        for (Match match : Regex.compile(pattern).findAll(text)) {
            StringBuilder line = new StringBuilder(match.start() + "-" + match.end());
            for (int i = 1; i <= match.groupCount(); i++) {
                line.append(',').append(match.group(i));
            }
            result.add(line.toString());
        }
        return result;
    }

    private static List<String> java(String pattern, String text) {
        List<String> result = new ArrayList<>();
        java.util.regex.Matcher matcher = Pattern.compile(pattern).matcher(text);
        while (matcher.find()) {
            StringBuilder line = new StringBuilder(matcher.start() + "-" + matcher.end());
            for (int i = 1; i <= matcher.groupCount(); i++) {
                line.append(',').append(matcher.group(i));
            }
            result.add(line.toString());
        }
        return result;
    }

    @ParameterizedTest
    @CsvSource(delimiter = ' ', value = {
            "abc xabcabc", "a*b aaabbab", "(a+)(b?) aabaa", "a|ab|abc abcab", "(a|ab)(c|bcd) abcdac",
            "[a-c]+ abcdcba", "[^a-c]+ xyabz", "\\d{2,3} 1234567", "\\d{2,3}? 1234567", "\\d{2,} 1234567",
            "(\\w+)@(\\w+)\\.com ann@mail.com,bob@test.com", "\\bcat\\b cat,concat,cat", "\\Bcat concat,cat",
            "^a|b$ aabb", "<.+> <a><b>", "<.+?> <a><b>", "x* axxa", "(?:ab)+ ababa", "((a)|(b))+ abba",
            "[a-] a-b", "[\\d\\-x]+ 1-x2y", "[\\W]+ a,.b", "[^\\d]+ a1b", "\\.\\*\\\\ .*\\"})
    void behavesLikeJava(String pattern, String text) {
        assertEquals(java(pattern, text), own(pattern, text));
    }

    private final Random random = new Random(132);

    // Random patterns. "canBeEmpty" tells if the result matches the empty text.
    private record Generated(String pattern, boolean canBeEmpty) {
    }

    private Generated generate(int depth) {

        switch (depth == 0 ? 0 : random.nextInt(6)) {
            case 1, 2 -> {
                Generated a = generate(depth - 1);
                Generated b = generate(depth - 1);
                return new Generated(a.pattern + b.pattern, a.canBeEmpty && b.canBeEmpty);
            }
            case 3 -> {
                Generated a = generate(depth - 1);
                Generated b = generate(depth - 1);
                return new Generated("(" + a.pattern + "|" + b.pattern + ")", a.canBeEmpty || b.canBeEmpty);
            }
            case 4, 5 -> {
                Generated body = generate(depth - 1);
                // Engines have different opinions about repeating nothing.
                if (body.canBeEmpty) {
                    return body;
                }
                String[] repeats = {"*", "+", "?", "{2}", "{1,3}", "{2,}", "*?", "+?", "??", "{0,2}?"};
                String repeat = repeats[random.nextInt(repeats.length)];
                boolean empty = repeat.startsWith("*") || repeat.startsWith("?") || repeat.startsWith("{0");
                return new Generated((random.nextBoolean() ? "(" : "(?:") + body.pattern + ")" + repeat, empty);
            }
            default -> {
                String[] atoms = {"a", "b", "c", ".", "[ab]", "[^a]", "\\b", "^", "$", "\\w"};
                int choice = random.nextInt(atoms.length);
                return new Generated(atoms[choice], choice >= 6 && choice <= 8);
            }
        }
    }

    private String randomText() {
        StringBuilder text = new StringBuilder();
        for (int i = random.nextInt(12); i > 0; i--) {
            text.append("abc ".charAt(random.nextInt(4)));
        }
        return text.toString();
    }

    @Test
    void randomPatternsFindTheSameAsJava() {
        for (int i = 0; i < 50_000; i++) {
            String pattern = generate(4).pattern;
            String text = randomText();
            List<String> expected = java(pattern, text);
            assertEquals(positions(expected), positions(own(pattern, text)), pattern + " in \"" + text + "\"");
            assertEquals(Pattern.matches(pattern, text), Regex.compile(pattern).matches(text), pattern);
        }
    }

    private static List<String> positions(List<String> matches) {
        return matches.stream().map(match -> match.replaceFirst(",.*", "")).toList();
    }

    @Test
    void repeatingNothingEnds() {
        assertTrue(Regex.compile("(a*)*").matches("aaa"));
        assertTrue(Regex.compile("(a*b*|c)*").matches("abcab"));
        assertTrue(Regex.compile("(|a)+").matches("aa"));
        assertFalse(Regex.compile("(a*)*").matches("ab"));
    }

    @Test
    @Timeout(10)
    void difficultPatternsAreFast() {
        assertFalse(Regex.compile("(a|aa)+b").matches("a".repeat(20_000)));
        assertFalse(Regex.compile("(a*)*b").matches("a".repeat(20_000)));
        String optional = "a?".repeat(100) + "a".repeat(100);
        assertTrue(Regex.compile(optional).matches("a".repeat(100)));
        assertTrue(Regex.compile("(a{100}){100}").matches("a".repeat(10_000)));
    }

    @Test
    void replacesMatches() {
        Regex regex = Regex.compile("(\\w+) (\\w+)");
        assertEquals("b a, d c!", regex.replaceAll("a b, c d!", match -> match.group(2) + " " + match.group(1)));
        assertEquals("-a-b-", Regex.compile("").replaceAll("ab", _ -> "-"));
    }

    @Test
    void unusedGroupsAreNull() {
        Match match = Regex.compile("(a)|(b)").find("b").orElseThrow();
        assertNull(match.group(1));
        assertEquals("b", match.group(2));
        assertThrows(IndexOutOfBoundsException.class, () -> match.group(3));
    }

    @ParameterizedTest
    @CsvSource({"(a, 0", "a), 1", "[ab, 0", "*a, 0", "a**, 2", "a|+, 2", "'a{3,1}', 1", "a{x}, 2", "'a{2', 3",
            "a{9999}, 2", "[c-a], 1", "[], 0", "x\\q, 1", "(?=a), 0", "a\\, 1"})
    void mistakesAreReportedWithTheirPosition(String pattern, int position) {
        RegexSyntaxException error = assertThrows(RegexSyntaxException.class, () -> Regex.compile(pattern));
        assertEquals(position, error.position(), error.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"((a{1000}){1000}){1000}", "(a{1000}){1000}"})
    void tooLargePatternsAreRefused(String pattern) {
        assertThrows(RegexSyntaxException.class, () -> Regex.compile(pattern));
        assertThrows(RegexSyntaxException.class, () -> Regex.compile("(".repeat(100_000)));
    }
}
