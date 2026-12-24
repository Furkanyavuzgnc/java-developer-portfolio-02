// 067-ShuntingYard.java
// Author: Furkan Yavuz Genç
// Description: The second step: Dijkstra's shunting-yard algorithm changes
// the usual notation to postfix notation, where no parentheses are needed.

package expression;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class ShuntingYard {

    // Postfix elements. A call remembers how many arguments it has.
    public sealed interface Step {

        record Push(double value) implements Step {
        }

        record Load(String variable) implements Step {
        }

        record Apply(OperatorType type) implements Step {
        }

        record Call(String function, int arguments) implements Step {
        }
    }

    // A function that is still open, with the number of arguments so far.
    private static final class OpenGroup {

        private final String function;
        private int arguments = 1;

        private OpenGroup(String function) {
            this.function = function;
        }
    }

    private final List<Step> output = new ArrayList<>();

    // Contains OperatorType values and OpenGroup objects.
    private final Deque<Object> stack = new ArrayDeque<>();

    public List<Step> convert(List<Token> tokens) {

        if (tokens.isEmpty()) {
            throw new ExpressionException("The expression is empty.");
        }

        // True when a number, a name or "(" must follow.
        boolean operandExpected = true;

        for (int i = 0; i < tokens.size(); i++) {

            Token token = tokens.get(i);

            switch (token) {

                case Token.Number(double value) -> {
                    requireOperand(operandExpected);
                    output.add(new Step.Push(value));
                    operandExpected = false;
                }

                case Token.Name(String name) -> {
                    requireOperand(operandExpected);

                    if (i + 1 < tokens.size() && tokens.get(i + 1) instanceof Token.LeftParenthesis) {
                        stack.push(new OpenGroup(name));
                        i++;

                        // A call without arguments, for example "random()".
                        if (i + 1 < tokens.size() && tokens.get(i + 1) instanceof Token.RightParenthesis) {
                            ((OpenGroup) stack.peek()).arguments = 0;
                            operandExpected = false;
                        }
                    } else {
                        output.add(new Step.Load(name));
                        operandExpected = false;
                    }
                }

                case Token.Operator(OperatorType type) -> {

                    // Only a sign may appear where an operand is expected.
                    if (operandExpected != (type == OperatorType.NEGATE)) {
                        throw new ExpressionException("The operator '" + type.symbol()
                                + "' needs a value on its left side.");
                    }

                    while (stack.peek() instanceof OperatorType top && type.waitsFor(top)) {
                        output.add(new Step.Apply((OperatorType) stack.pop()));
                    }

                    stack.push(type);
                    operandExpected = true;
                }

                case Token.LeftParenthesis _ -> {
                    requireOperand(operandExpected);
                    stack.push(new OpenGroup(null));
                }

                case Token.Comma _ -> {
                    requireValueBefore(operandExpected, ",");

                    OpenGroup group = popUntilGroup();

                    if (group.function == null) {
                        throw new ExpressionException("A comma is only allowed inside a function call.");
                    }

                    group.arguments++;
                    stack.push(group);
                    operandExpected = true;
                }

                case Token.RightParenthesis _ -> {
                    requireValueBefore(operandExpected, ")");

                    OpenGroup group = popUntilGroup();

                    if (group.function != null) {
                        output.add(new Step.Call(group.function, group.arguments));
                    }

                    operandExpected = false;
                }
            }
        }

        requireValueBefore(operandExpected, "the end");

        // The remaining operators are already in the correct order.
        while (!stack.isEmpty()) {
            if (stack.pop() instanceof OperatorType type) {
                output.add(new Step.Apply(type));
            } else {
                throw new ExpressionException("A closing parenthesis is missing.");
            }
        }

        return output;
    }

    private OpenGroup popUntilGroup() {

        while (!stack.isEmpty()) {
            switch (stack.pop()) {
                case OperatorType type -> output.add(new Step.Apply(type));
                case OpenGroup group -> {
                    return group;
                }
                default -> throw new IllegalStateException("Unexpected object on the stack.");
            }
        }

        throw new ExpressionException("An opening parenthesis is missing.");
    }

    private void requireOperand(boolean operandExpected) {
        if (!operandExpected) {
            throw new ExpressionException("An operator is missing between two values.");
        }
    }

    private void requireValueBefore(boolean operandExpected, String place) {
        if (operandExpected) {
            throw new ExpressionException("A value is missing before " + place + ".");
        }
    }
}
