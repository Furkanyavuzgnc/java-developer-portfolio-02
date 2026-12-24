// 067-Tokenizer.java
// Author: Furkan Yavuz Genç
// Description: The first step: splits the text of an expression into tokens.

package expression;

import java.util.ArrayList;
import java.util.List;

public class Tokenizer {

    private final String text;
    private int position;

    public Tokenizer(String text) {
        this.text = text;
    }

    public List<Token> tokenize() {

        List<Token> tokens = new ArrayList<>();

        while (position < text.length()) {

            char symbol = text.charAt(position);

            if (Character.isWhitespace(symbol)) {
                position++;
            } else if (isDigit(symbol) || symbol == '.') {
                tokens.add(readNumber());
            } else if (isLetter(symbol)) {
                tokens.add(readName());
            } else {
                tokens.add(readSymbol(symbol, tokens));
                position++;
            }
        }

        return tokens;
    }

    private Token readNumber() {

        int start = position;

        while (position < text.length() && (isDigit(text.charAt(position)) || text.charAt(position) == '.')) {
            position++;
        }

        String number = text.substring(start, position);

        try {
            return new Token.Number(Double.parseDouble(number));
        } catch (NumberFormatException e) {
            throw new ExpressionException("'" + number + "' is not a valid number.");
        }
    }

    private Token readName() {

        int start = position;

        while (position < text.length()
                && (isLetter(text.charAt(position)) || isDigit(text.charAt(position)))) {
            position++;
        }

        return new Token.Name(text.substring(start, position));
    }

    private Token readSymbol(char symbol, List<Token> previous) {

        return switch (symbol) {
            case '(' -> new Token.LeftParenthesis();
            case ')' -> new Token.RightParenthesis();
            case ',' -> new Token.Comma();
            case '+' -> new Token.Operator(OperatorType.ADD);
            case '-' -> new Token.Operator(isSign(previous) ? OperatorType.NEGATE : OperatorType.SUBTRACT);
            case '*' -> new Token.Operator(OperatorType.MULTIPLY);
            case '/' -> new Token.Operator(OperatorType.DIVIDE);
            case '%' -> new Token.Operator(OperatorType.REMAINDER);
            case '^' -> new Token.Operator(OperatorType.POWER);
            default -> throw new ExpressionException(
                    "Unexpected character '" + symbol + "' at position " + (position + 1) + ".");
        };
    }

    // A minus is a sign at the start and after an operator, a comma or "(".
    private boolean isSign(List<Token> previous) {

        return previous.isEmpty() || switch (previous.getLast()) {
            case Token.Operator _, Token.LeftParenthesis _, Token.Comma _ -> true;
            default -> false;
        };
    }

    private static boolean isDigit(char symbol) {
        return symbol >= '0' && symbol <= '9';
    }

    private static boolean isLetter(char symbol) {
        return Character.isLetter(symbol) || symbol == '_';
    }
}
