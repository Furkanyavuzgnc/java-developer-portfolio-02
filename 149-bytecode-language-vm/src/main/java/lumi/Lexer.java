// 149-Lexer.java
// Author: Furkan Yavuz Genç
// Description: Splits the source code into tokens.

package lumi;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

final class Lexer {

    private static final Set<String> KEYWORDS = Set.of("let", "fn", "return", "if", "else", "while", "for", "in",
            "break", "continue", "true", "false", "nil", "and", "or", "not");
    private static final Set<String> LONG_SYMBOLS = Set.of("==", "!=", "<=", ">=");
    private static final String SHORT_SYMBOLS = "+-*/%<>=(){}[],;";

    private final String source;
    private final List<Token> tokens = new ArrayList<>();
    private int position;
    private int line = 1;

    private Lexer(String source) {
        this.source = source;
    }

    static List<Token> tokenize(String source) {
        return new Lexer(source).tokenize();
    }

    private List<Token> tokenize() {

        while (position < source.length()) {

            char c = source.charAt(position);

            if (c == '\n') {
                line++;
                position++;
            } else if (Character.isWhitespace(c)) {
                position++;
            } else if (c == '#') {
                while (position < source.length() && source.charAt(position) != '\n') {
                    position++;
                }
            } else if (isDigit(c)) {
                number();
            } else if (isLetter(c)) {
                int start = position;
                while (position < source.length() && (isLetter(source.charAt(position))
                        || isDigit(source.charAt(position)))) {
                    position++;
                }
                String word = source.substring(start, position);
                add(KEYWORDS.contains(word) ? Token.Type.KEYWORD : Token.Type.NAME, word);
            } else if (c == '"') {
                text();
            } else if (position + 1 < source.length()
                    && LONG_SYMBOLS.contains(source.substring(position, position + 2))) {
                add(Token.Type.SYMBOL, source.substring(position, position + 2));
                position += 2;
            } else if (SHORT_SYMBOLS.indexOf(c) >= 0) {
                add(Token.Type.SYMBOL, String.valueOf(c));
                position++;
            } else {
                throw new LumiException(line, "Unexpected character: " + c);
            }
        }

        add(Token.Type.END, "end of the program");
        return tokens;
    }

    private void add(Token.Type type, String text) {
        tokens.add(new Token(type, text, line));
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private static boolean isLetter(char c) {
        return Character.isLetter(c) || c == '_';
    }

    private void number() {
        int start = position;
        skipDigits();
        if (position + 1 < source.length() && source.charAt(position) == '.' && isDigit(source.charAt(position + 1))) {
            position++;
            skipDigits();
        }
        add(Token.Type.NUMBER, source.substring(start, position));
    }

    private void skipDigits() {
        while (position < source.length() && isDigit(source.charAt(position))) {
            position++;
        }
    }

    private void text() {

        int startLine = line;
        StringBuilder text = new StringBuilder();
        position++;

        while (position < source.length() && source.charAt(position) != '"') {
            char c = source.charAt(position++);
            if (c == '\n') {
                line++;
            }
            if (c == '\\' && position < source.length()) {
                char escaped = source.charAt(position++);
                c = switch (escaped) {
                    case 'n' -> '\n';
                    case 't' -> '\t';
                    case '"', '\\' -> escaped;
                    default -> throw new LumiException(line, "Unknown escape sequence: \\" + escaped);
                };
            }
            text.append(c);
        }

        if (position == source.length()) {
            throw new LumiException(startLine, "A quotation mark is missing.");
        }

        position++;
        add(Token.Type.TEXT, text.toString());
    }
}
