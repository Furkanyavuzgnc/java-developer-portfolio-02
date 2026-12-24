// 127-InlineRenderer.java
// Author: Furkan Yavuz Genç
// Description: The second step: converts the text inside of a block, for
// example **bold** and links.

package markdown;

import java.util.Locale;
import java.util.Set;

/*
 * Every character of the input is either part of a known pattern or is escaped.
 * There is no way for the author of the text to insert own HTML.
 */
final class InlineRenderer {

    private static final String ESCAPABLE = "\\`*_{}[]()<>#+-.!|~\"'&:/";
    private static final Set<String> SAFE_SCHEMES = Set.of("http", "https", "mailto");
    private static final int MAX_DEPTH = 20;

    private InlineRenderer() {
    }

    static String render(String text) {
        return render(text, 0, true);
    }

    private static String render(String text, int depth, boolean linksAllowed) {

        StringBuilder out = new StringBuilder();
        int i = 0;

        while (i < text.length()) {

            int next = depth > MAX_DEPTH ? -1 : renderSpecial(text, i, depth, linksAllowed, out);

            if (next > i) {
                i = next;
            } else {
                Html.appendEscaped(out, text.charAt(i));
                i++;
            }
        }

        return out.toString();
    }

    // Returns the position after the pattern, or -1 if there is none here.
    private static int renderSpecial(String text, int start, int depth, boolean linksAllowed, StringBuilder out) {
        return switch (text.charAt(start)) {
            case '\\' -> escape(text, start, out);
            case '`' -> code(text, start, out);
            case '*', '_', '~' -> emphasis(text, start, depth, linksAllowed, out);
            case '!' -> text.startsWith("![", start) ? link(text, start + 1, depth, true, out) : -1;
            case '[' -> linksAllowed ? link(text, start, depth, false, out) : -1;
            case '<' -> linksAllowed ? autoLink(text, start, out) : -1;
            case ' ' -> lineBreak(text, start, out);
            default -> -1;
        };
    }

    private static int escape(String text, int start, StringBuilder out) {

        if (start + 1 == text.length()) {
            return -1;
        }

        char next = text.charAt(start + 1);

        if (next == '\n') {
            out.append("<br>\n");
            return start + 2;
        }
        if (ESCAPABLE.indexOf(next) >= 0) {
            Html.appendEscaped(out, next);
            return start + 2;
        }

        return -1;
    }

    // Two spaces at the end of a line force a line break.
    private static int lineBreak(String text, int start, StringBuilder out) {

        int end = start;

        while (end < text.length() && text.charAt(end) == ' ') {
            end++;
        }

        if (end < text.length() && text.charAt(end) == '\n') {
            out.append(end - start >= 2 ? "<br>\n" : "\n");
            return end + 1;
        }

        return -1;
    }

    // The number of backticks at the end must be the same as at the start.
    private static int code(String text, int start, StringBuilder out) {

        int length = runLength(text, start);
        int end = start + length;

        while ((end = text.indexOf('`', end)) >= 0) {

            int closing = runLength(text, end);

            if (closing == length) {
                String content = text.substring(start + length, end).replace('\n', ' ');
                // "`` `a` ``" needs spaces to show a backtick at the border.
                if (content.length() > 2 && content.startsWith(" ") && content.endsWith(" ")) {
                    content = content.substring(1, content.length() - 1);
                }
                out.append("<code>").append(Html.escape(content)).append("</code>");
                return end + closing;
            }

            end += closing;
        }

        // Not closed: print all backticks, so they are not tested again.
        out.append("`".repeat(length));
        return start + length;
    }

    private static int emphasis(String text, int start, int depth, boolean linksAllowed, StringBuilder out) {

        char marker = text.charAt(start);
        int length = Math.min(runLength(text, start), 3);

        if (marker == '~' && length != 2 || !opens(text, start, start + length, marker)) {
            return -1;
        }

        // Try the longest marker first: *** = bold and italic
        for (int size = length; size >= 1; size--) {

            int end = marker == '~' && size != 2 ? -1 : findClosing(text, start + size, marker, size);

            if (end >= 0) {
                String content = render(text.substring(start + size, end), depth + 1, linksAllowed);
                out.append(switch (size) {
                    case 3 -> "<em><strong>" + content + "</strong></em>";
                    case 2 -> marker == '~' ? "<del>" + content + "</del>" : "<strong>" + content + "</strong>";
                    default -> "<em>" + content + "</em>";
                });
                return end + size;
            }
        }

        return -1;
    }

    // "2 * 3" and "snake_case_name" must stay normal text.
    private static boolean opens(String text, int start, int end, char marker) {
        return end < text.length() && !Character.isWhitespace(text.charAt(end))
                && !(marker == '_' && start > 0 && Character.isLetterOrDigit(text.charAt(start - 1)));
    }

    private static int findClosing(String text, int from, char marker, int size) {

        int i = from;

        while (i < text.length()) {

            char c = text.charAt(i);

            if (c == '\\') {
                i += 2;
            } else if (c == '`') {
                // Markers inside of code do not count.
                i = afterCode(text, i);
            } else if (c == marker) {
                int run = runLength(text, i);
                boolean afterText = i > from && !Character.isWhitespace(text.charAt(i - 1));
                boolean insideWord = marker == '_' && i + run < text.length()
                        && Character.isLetterOrDigit(text.charAt(i + run));
                if (afterText && !insideWord && (run == size || run > size && run >= 3)) {
                    // For "***" use the last characters of the run.
                    return i + run - size;
                }
                i += run;
            } else {
                i++;
            }
        }

        return -1;
    }

    private static int afterCode(String text, int start) {

        int length = runLength(text, start);
        int end = start + length;

        while ((end = text.indexOf('`', end)) >= 0) {
            int closing = runLength(text, end);
            if (closing == length) {
                return end + closing;
            }
            end += closing;
        }

        return start + length;
    }

    private static int runLength(String text, int start) {
        int end = start;
        while (end < text.length() && text.charAt(end) == text.charAt(start)) {
            end++;
        }
        return end - start;
    }

    // [text](address "title") or ![description](address)
    private static int link(String text, int start, int depth, boolean image, StringBuilder out) {

        int labelEnd = closingBracket(text, start, '[', ']');

        if (labelEnd < 0 || labelEnd + 1 >= text.length() || text.charAt(labelEnd + 1) != '(') {
            return -1;
        }

        int end = closingBracket(text, labelEnd + 1, '(', ')');

        if (end < 0) {
            return -1;
        }

        String label = text.substring(start + 1, labelEnd);
        String target = text.substring(labelEnd + 2, end).strip();
        String title = "";
        int space = target.indexOf(' ');

        if (space > 0) {
            title = target.substring(space).strip();
            target = target.substring(0, space);
            if (title.length() < 2 || !title.startsWith("\"") || !title.endsWith("\"")) {
                return -1;
            }
            title = " title=\"" + Html.escape(title.substring(1, title.length() - 1)) + "\"";
        }

        // Links inside of links are not allowed in HTML.
        String content = image ? "" : render(label, depth + 1, false);

        if (!isSafe(target)) {
            out.append(image ? Html.escape(label) : content);
        } else if (image) {
            out.append("<img src=\"").append(Html.escape(target)).append("\" alt=\"").append(Html.escape(label))
                    .append('"').append(title).append('>');
        } else {
            out.append("<a href=\"").append(Html.escape(target)).append('"').append(title).append('>')
                    .append(content).append("</a>");
        }

        return end + 1;
    }

    private static int closingBracket(String text, int start, char open, char close) {

        int level = 0;

        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\') {
                i++;
            } else if (c == open) {
                level++;
            } else if (c == close && --level == 0) {
                return i;
            }
        }

        return -1;
    }

    // <https://example.com>
    private static int autoLink(String text, int start, StringBuilder out) {

        int end = text.indexOf('>', start);

        if (end < 0) {
            return -1;
        }

        String target = text.substring(start + 1, end);

        if (!target.matches("https?://[^\\s<>\"]+")) {
            return -1;
        }

        out.append("<a href=\"").append(Html.escape(target)).append("\">").append(Html.escape(target)).append("</a>");
        return end + 1;
    }

    /*
     * Only known schemes and relative addresses are allowed. A list of
     * forbidden schemes would never be complete. Browsers ignore some control
     * characters ("java\nscript:"), therefore they are not allowed at all.
     */
    private static boolean isSafe(String target) {

        if (target.chars().anyMatch(c -> c <= ' ' || c == 127)) {
            return false;
        }

        int colon = target.indexOf(':');

        if (colon < 0) {
            return true;
        }

        String scheme = target.substring(0, colon).toLowerCase(Locale.ROOT);

        // "page#a:b" contains a colon, but no scheme.
        return SAFE_SCHEMES.contains(scheme) || scheme.contains("/") || scheme.contains("#") || scheme.contains("?");
    }
}
