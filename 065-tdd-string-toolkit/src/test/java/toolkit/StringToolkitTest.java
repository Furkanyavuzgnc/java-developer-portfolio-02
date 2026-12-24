// 065-StringToolkitTest.java
// Author: Furkan Yavuz Genç
// Description: The tests that were written before the code. They show normal
// cases, edge cases and expected errors.

package toolkit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("String toolkit")
class StringToolkitTest {

    @Nested
    @DisplayName("slugify")
    class Slugify {

        @ParameterizedTest(name = "\"{0}\" becomes \"{1}\"")
        @CsvSource({
                "'Hello, World!', hello-world",
                "'  many   spaces  ', many-spaces",
                "'Crème Brûlée', creme-brulee",
                "'Çalışkan Öğrenci', caliskan-ogrenci",
                "'IĞDIR İlçesi', igdir-ilcesi",
                "'Java 25', java-25",
                "'!!!', ''"
        })
        void createsReadableAddresses(String text, String expected) {
            assertEquals(expected, StringToolkit.slugify(text));
        }
    }

    @Nested
    @DisplayName("naming styles")
    class NamingStyles {

        @ParameterizedTest
        @CsvSource({
                "user_first_name, userFirstName",
                "'User first name', userFirstName",
                "HTTPServer, httpServer",
                "parseHTMLFile, parseHtmlFile",
                "'', ''"
        })
        void convertsToCamelCase(String text, String expected) {
            assertEquals(expected, StringToolkit.toCamelCase(text));
        }

        @ParameterizedTest
        @CsvSource({
                "userFirstName, user_first_name",
                "HTTPServer, http_server",
                "'kebab-case-text', kebab_case_text",
                "version2Beta, version2_beta"
        })
        void convertsToSnakeCase(String text, String expected) {
            assertEquals(expected, StringToolkit.toSnakeCase(text));
        }

        @Test
        void capitalizeKeepsTheRest() {
            assertAll(
                    () -> assertEquals("Java", StringToolkit.capitalize("java")),
                    () -> assertEquals("IPhone", StringToolkit.capitalize("iPhone")),
                    () -> assertEquals("", StringToolkit.capitalize("")));
        }
    }

    @Nested
    @DisplayName("truncate")
    class Truncate {

        @Test
        void keepsShortText() {
            assertEquals("short", StringToolkit.truncate("short", 5));
        }

        @Test
        void cutsAtAWordBoundary() {
            assertEquals("The quick...", StringToolkit.truncate("The quick brown fox", 14));
        }

        @Test
        void keepsAWordThatFitsExactly() {
            assertEquals("The quick...", StringToolkit.truncate("The quick brown fox", 12));
        }

        @Test
        void cutsASingleLongWord() {
            assertEquals("Donau...", StringToolkit.truncate("Donaudampfschifffahrt", 8));
        }

        @Test
        void rejectsATooSmallLimit() {
            assertThrows(IllegalArgumentException.class, () -> StringToolkit.truncate("text", 3));
        }
    }

    @Nested
    @DisplayName("wrap")
    class Wrap {

        @Test
        void breaksBetweenWords() {
            assertEquals(List.of("one two", "three", "four"), StringToolkit.wrap("one two three four", 7));
        }

        @Test
        void splitsWordsThatAreTooLong() {
            assertEquals(List.of("a", "abcd", "efgh", "i b"), StringToolkit.wrap("a abcdefghi b", 4));
        }

        @Test
        void returnsNoLinesForEmptyText() {
            assertTrue(StringToolkit.wrap("   ", 10).isEmpty());
        }

        @ParameterizedTest
        @ValueSource(ints = {1, 2, 5, 11, 80})
        void neverCreatesLongerLines(int width) {
            String text = "Tests describe how the code should behave";
            assertTrue(StringToolkit.wrap(text, width).stream().allMatch(line -> line.length() <= width));
        }
    }

    @Nested
    @DisplayName("checks")
    class Checks {

        @ParameterizedTest
        @ValueSource(strings = {"", "a", "level", "Never odd or even", "Ey Edip, Adana'da pide ye!"})
        void recognizesPalindromes(String text) {
            assertTrue(StringToolkit.isPalindrome(text));
        }

        @ParameterizedTest
        @ValueSource(strings = {"ab", "Java", "almost tsomla!x"})
        void rejectsOtherText(String text) {
            assertFalse(StringToolkit.isPalindrome(text));
        }

        @ParameterizedTest
        @CsvSource({"'', true", "'(a[b]{c})', true", "'(]', false", "'((', false", "')(', false"})
        void checksBrackets(String text, boolean expected) {
            assertEquals(expected, StringToolkit.hasBalancedBrackets(text));
        }
    }

    @Nested
    @DisplayName("mask")
    class Mask {

        @ParameterizedTest
        @CsvSource({"secret, 2, ****et", "abc, 0, ***", "abc, 5, abc", "'', 3, ''"})
        void hidesTheBeginning(String text, int visible, String expected) {
            assertEquals(expected, StringToolkit.mask(text, visible));
        }

        @Test
        void rejectsNegativeLengths() {
            assertThrows(IllegalArgumentException.class, () -> StringToolkit.mask("abc", -1));
        }
    }

    @Test
    void nullIsRejectedWithAClearMessage() {

        NullPointerException error = assertThrows(NullPointerException.class,
                () -> StringToolkit.slugify(null));
        assertEquals("text must not be null", error.getMessage());
    }
}
