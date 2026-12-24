// 067-Token.java
// Author: Furkan Yavuz Genç
// Description: The smallest parts of an expression: numbers, names,
// operators, parentheses and commas.

package expression;

public sealed interface Token {

    record Number(double value) implements Token {
    }

    // The name of a variable or a function.
    record Name(String text) implements Token {
    }

    record Operator(OperatorType type) implements Token {
    }

    record LeftParenthesis() implements Token {
    }

    record RightParenthesis() implements Token {
    }

    record Comma() implements Token {
    }
}
