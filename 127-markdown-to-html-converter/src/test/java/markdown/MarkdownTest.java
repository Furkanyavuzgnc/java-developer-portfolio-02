// 127-MarkdownTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the syntax and the protection against dangerous input.

package markdown;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarkdownTest {

    private static void assertHtml(String expected, String markdown) {
        assertEquals(expected, Markdown.convert(markdown).html());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '$', quoteCharacter = '§', value = {
            "plain text$ plain text",
            "*a* _b_$ <em>a</em> <em>b</em>",
            "**a** __b__$ <strong>a</strong> <strong>b</strong>",
            "***a***$ <em><strong>a</strong></em>",
            "**a *b* c**$ <strong>a <em>b</em> c</strong>",
            "*a **b***$ <em>a <strong>b</strong></em>",
            "~~a~~ ~b~$ <del>a</del> ~b~",
            "2 * 3 * 4$ 2 * 3 * 4",
            "snake_case_name$ snake_case_name",
            "**open$ **open",
            "\\*a\\*$ *a*",
            "`a*b*`$ <code>a*b*</code>",
            "`` a`b ``$ <code>a`b</code>",
            "`open$ `open",
            "*a `*` b*$ <em>a <code>*</code> b</em>",
            "[a](b.html)$ <a href=\"b.html\">a</a>",
            "[*a*](b \"t\")$ <a href=\"b\" title=\"t\"><em>a</em></a>",
            "[a](b(c))$ <a href=\"b(c)\">a</a>",
            "[a] (b)$ [a] (b)",
            "![x](y.png)$ <img src=\"y.png\" alt=\"x\">",
            "[![x](y.png)](z)$ <a href=\"z\"><img src=\"y.png\" alt=\"x\"></a>",
            "<https://a.b/?x=1&y=2>$ <a href=\"https://a.b/?x=1&amp;y=2\">https://a.b/?x=1&amp;y=2</a>"})
    void rendersInlineSyntax(String markdown, String html) {
        assertHtml("<p>" + html + "</p>\n", markdown);
    }

    @Test
    void headingsHaveUniqueIds() {
        assertHtml("<h1 id=\"a-b\">A <em>b</em></h1>\n<h3 id=\"a-b-2\">A b!</h3>\n<p>#no heading</p>\n",
                "# A *b* #\n### A b!\n#no heading");
        assertEquals(List.of("section"), Markdown.convert("# !!").headings().stream()
                .map(Markdown.HeadingInfo::id).toList());
    }

    @Test
    void paragraphsAndLineBreaks() {
        assertHtml("<p>a\nb<br>\nc<br>\nd</p>\n<p>e</p>\n", "a\nb  \nc\\\nd\n\n\n  e  ");
    }

    @Test
    void codeIsNeverInterpreted() {
        assertHtml("<pre><code class=\"language-java\">a &lt; b\n\n# *x*</code></pre>\n<p>y</p>\n",
                "```java\na < b\n\n# *x*\n```\ny");
        assertHtml("<pre><code>open</code></pre>\n", "~~~\nopen");
    }

    @Test
    void nestedLists() {
        assertHtml("""
                <ul>
                <li>a
                <ul>
                <li>b</li>
                <li>c</li>
                </ul>
                </li>
                <li>d</li>
                </ul>
                """, "- a\n  - b\n  - c\n- d");
    }

    @Test
    void orderedAndLooseLists() {
        assertHtml("<ol start=\"3\">\n<li>a</li>\n<li>b</li>\n</ol>\n", "3. a\n4. b");
        assertHtml("<ul>\n<li><p>a</p>\n</li>\n<li><p>b</p>\n</li>\n</ul>\n", "- a\n\n- b");
        assertHtml("<ul>\n<li>a</li>\n</ul>\n<ol>\n<li>b</li>\n</ol>\n", "- a\n1. b");
    }

    @Test
    void quotesContainOtherBlocks() {
        assertHtml("<blockquote>\n<h2 id=\"a\">a</h2>\n<blockquote>\n<p>b</p>\n</blockquote>\n</blockquote>\n",
                "> ## a\n> > b");
    }

    @Test
    void tablesWithAlignmentAndMissingCells() {
        assertHtml("""
                <table>
                <thead>
                <tr><th style="text-align: left">a</th><th style="text-align: center">b|c</th></tr>
                </thead>
                <tbody>
                <tr><td style="text-align: left"><strong>1</strong></td><td style="text-align: center"></td></tr>
                </tbody>
                </table>
                """, "| a | b\\|c |\n|:--|:-:|\n| **1** |");
        assertHtml("<p>a | b\nc</p>\n", "a | b\nc");
    }

    @Test
    void rulesAreNotLists() {
        assertHtml("<hr>\n<hr>\n<ul>\n<li>a</li>\n</ul>\n", "---\n* * *\n* a");
    }

    @ParameterizedTest
    @ValueSource(strings = {"[a](javascript:alert(1))", "[a](JaVaScript:alert(1))", "[a](data:text/html,x)",
            "[a](vbscript:x)", "![a](javascript:x)", "[a](java\u0001script:x)", "[a](file:///c:/x)",
            "[a](javascript&colon;alert(1):x)"})
    void dangerousAddressesAreRemoved(String markdown) {
        String html = Markdown.convert(markdown).html();
        assertFalse(html.contains("href"), html);
        assertFalse(html.contains("src"), html);
    }

    // Random text must never lead to unknown tags or attributes, and all tags
    // must be closed in the correct order.
    @Test
    void randomInputCreatesOnlySafeAndCompleteHtml() {

        String[] parts = {"*", "**", "_", "`", "```\n", "[", "](", ")", "!", "<script>", "\"", "'", "<", ">", "&", "\n",
                "\n\n", "- ", "  ", "1. ", "> ", "# ", "|", "|-|-|\n", "\\", "a", " b ", "javascript:", "http://x",
                " onclick=\"x\"", "~~", "---\n", "(", "]"};
        Pattern tag = Pattern.compile("<(/?)([a-z0-9]+)((?: [a-z]+=\"[^\"<>]*\")*)>|[<>]");
        Set<String> known = Set.of("p", "em", "strong", "del", "code", "pre", "a", "img", "h1", "h2", "h3", "h4", "h5",
                "h6", "ul", "ol", "li", "blockquote", "table", "thead", "tbody", "tr", "th", "td", "hr", "br");
        Random random = new Random(127);

        for (int i = 0; i < 30_000; i++) {

            StringBuilder text = new StringBuilder();
            for (int k = random.nextInt(25); k >= 0; k--) {
                text.append(parts[random.nextInt(parts.length)]);
            }

            String html = Markdown.convert(text.toString()).html();
            Matcher matcher = tag.matcher(html);
            Deque<String> open = new ArrayDeque<>();

            while (matcher.find()) {
                assertTrue(matcher.group(2) != null && known.contains(matcher.group(2)), text + "\n" + html);
                assertFalse(matcher.group(3).matches("(?s).*( on\\w+=|=\"javascript:).*"), text + "\n" + html);
                if (Set.of("hr", "br", "img").contains(matcher.group(2))) {
                    continue;
                }
                if (matcher.group(1).isEmpty()) {
                    open.push(matcher.group(2));
                } else {
                    assertEquals(open.pop(), matcher.group(2), text + "\n" + html);
                }
            }

            assertTrue(open.isEmpty(), text + "\n" + html);
        }
    }

    @Test
    @Timeout(20)
    void extremeInputIsNoProblem() {
        for (String part : List.of(">", "- ", "*a ", "[", "![", "`a", "**", "|", "<", "\\", "_a", "[a](")) {
            Markdown.convert(part.repeat(5_000));
        }
    }
}
