// 144-Lexer.java
// Author: Furkan Yavuz Genç
// Description: Splits a formula into tokens.

package formula;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Lexer {

    // The order is important: "<=" must be tried before "<".
    private static final Pattern TOKEN = Pattern.compile("""
            (?<space>\\s+)
            |(?<number>(?:\\d+(?:\\.\\d*)?|\\.\\d+)(?:[eE][+-]?\\d+)?)
            |(?<text>"(?:[^"]|"")*+")
            |(?<broken>\\#REF!)
            |(?<reference>\\$?[A-Za-z]+\\$?\\d+(?![A-Za-z0-9(]))
            |(?<name>[A-Za-z][A-Za-z0-9]*)
            |(?<symbol><=|>=|<>|[-+*/^&=<>%(),:])
            """, Pattern.COMMENTS);

    private Lexer() {
    }

    static List<Token> tokenize(String formula) {

        List<Token> tokens = new ArrayList<>();
        Matcher matcher = TOKEN.matcher(formula);
        int position = 0;

        while (position < formula.length()) {

            if (!matcher.find(position) || matcher.start() != position) {
                throw FormulaException.syntax(formula.charAt(position) == '"' ? "A quotation mark is missing."
                        : "Unexpected character: " + formula.charAt(position));
            }

            String text = matcher.group();

            if (matcher.group("number") != null) {
                tokens.add(new Token(Token.Type.NUMBER, text, position));
            } else if (matcher.group("text") != null) {
                tokens.add(new Token(Token.Type.TEXT, text, position));
            } else if (matcher.group("broken") != null) {
                tokens.add(new Token(Token.Type.BROKEN_REFERENCE, text, position));
            } else if (matcher.group("reference") != null) {
                tokens.add(new Token(Token.Type.REFERENCE, text.toUpperCase(Locale.ROOT), position));
            } else if (matcher.group("name") != null) {
                tokens.add(new Token(Token.Type.NAME, text.toUpperCase(Locale.ROOT), position));
            } else if (matcher.group("symbol") != null) {
                tokens.add(new Token(Token.Type.SYMBOL, text, position));
            }

            position = matcher.end();
        }

        tokens.add(new Token(Token.Type.END, "", formula.length()));
        return tokens;
    }
}
