// 067-OperatorType.java
// Author: Furkan Yavuz Genç
// Description: The operators with their precedence, associativity and
// calculation.

package expression;

import java.util.function.DoubleBinaryOperator;

public enum OperatorType {

    ADD("+", 1, false, Double::sum),
    SUBTRACT("-", 1, false, (a, b) -> a - b),
    MULTIPLY("*", 2, false, (a, b) -> a * b),
    DIVIDE("/", 2, false, OperatorType::divide),
    REMAINDER("%", 2, false, (a, b) -> a % b),

    // The unary minus has only one operand. The left one is always zero.
    NEGATE("neg", 3, true, (zero, a) -> -a),

    // Powers are calculated from right to left: 2^3^2 = 2^9.
    POWER("^", 4, true, Math::pow);

    private final String symbol;
    private final int precedence;
    private final boolean rightAssociative;
    private final DoubleBinaryOperator calculation;

    OperatorType(String symbol, int precedence, boolean rightAssociative,
                 DoubleBinaryOperator calculation) {
        this.symbol = symbol;
        this.precedence = precedence;
        this.rightAssociative = rightAssociative;
        this.calculation = calculation;
    }

    public String symbol() {
        return symbol;
    }

    public double apply(double left, double right) {
        return calculation.applyAsDouble(left, right);
    }

    // Must the operator on the stack be calculated before this one?
    public boolean waitsFor(OperatorType onStack) {

        // A sign before a number starts a new operand, so it waits for nothing.
        if (this == NEGATE) {
            return false;
        }

        return onStack.precedence > precedence
                || onStack.precedence == precedence && !rightAssociative;
    }

    private static double divide(double a, double b) {

        if (b == 0) {
            throw new ExpressionException("Division by zero.");
        }

        return a / b;
    }
}
