// 127-Html.java
// Author: Furkan Yavuz Genç
// Description: Escapes characters that have a special meaning in HTML.

package markdown;

final class Html {

    private Html() {
    }

    static void appendEscaped(StringBuilder out, char c) {
        switch (c) {
            case '&' -> out.append("&amp;");
            case '<' -> out.append("&lt;");
            case '>' -> out.append("&gt;");
            case '"' -> out.append("&quot;");
            case '\'' -> out.append("&#39;");
            // HTML does not allow this character, browsers replace it too.
            case '\0' -> out.append('\uFFFD');
            default -> out.append(c);
        }
    }

    static String escape(String text) {
        StringBuilder out = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            appendEscaped(out, text.charAt(i));
        }
        return out.toString();
    }
}
