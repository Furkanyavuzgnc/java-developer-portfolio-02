// 144-Evaluator.java
// Author: Furkan Yavuz Genç
// Description: Calculates the value of a syntax tree.

package formula;

import sheet.Ref;
import sheet.Value;

import java.util.List;

public final class Evaluator {

    // Reads the values of other cells. They are already calculated.
    @FunctionalInterface
    public interface Cells {
        Value value(Ref ref);
    }

    private final Cells cells;

    private Evaluator(Cells cells) {
        this.cells = cells;
    }

    // An error in a source becomes the result, so the user can see where it
    // came from.
    public static Value evaluate(Expression expression, Cells cells) {
        try {
            Value value = new Evaluator(cells).value(expression);
            // An empty cell is shown as 0 if a formula refers to it.
            return value instanceof Value.Blank ? new Value.Num(0) : value;
        } catch (FormulaException e) {
            return e.problem();
        }
    }

    Value value(Expression expression) {
        return switch (expression) {
            case Expression.Constant(var value) -> value;
            case Expression.Cell(var ref) -> read(ref);
            case Expression.Range _ -> throw FormulaException.value("A range is only possible inside of a function.");
            case Expression.Negative(var operand) -> number(-number(operand));
            case Expression.Percent(var operand) -> number(number(operand) / 100);
            case Expression.Binary binary -> binary(binary);
            case Expression.Call(var function, var arguments) -> function.call(this, arguments);
        };
    }

    private Value read(Ref ref) {
        Value value = cells.value(ref);
        if (value instanceof Value.Problem problem) {
            throw new FormulaException(problem);
        }
        return value;
    }

    List<Value> values(Expression.Range range) {
        return range.cells().stream().map(this::read).toList();
    }

    private Value binary(Expression.Binary binary) {

        Value left = value(binary.left());
        Value right = value(binary.right());

        return switch (binary.operator()) {
            case "&" -> new Value.Text(left.toString() + right);
            case "+" -> number(toNumber(left) + toNumber(right));
            case "-" -> number(toNumber(left) - toNumber(right));
            case "*" -> number(toNumber(left) * toNumber(right));
            case "/" -> {
                double divisor = toNumber(right);
                double dividend = toNumber(left);
                if (divisor == 0) {
                    throw new FormulaException("#DIV/0!", "Division by zero is not possible.");
                }
                yield number(dividend / divisor);
            }
            case "^" -> number(Math.pow(toNumber(left), toNumber(right)));
            default -> new Value.Logical(compare(binary.operator(), left, right));
        };
    }

    static boolean compare(String operator, Value left, Value right) {
        int order = order(left, right);
        return switch (operator) {
            case "=" -> order == 0;
            case "<>" -> order != 0;
            case "<" -> order < 0;
            case "<=" -> order <= 0;
            case ">" -> order > 0;
            case ">=" -> order >= 0;
            default -> throw new IllegalArgumentException(operator);
        };
    }

    // Different types: numbers < texts < logical values. An empty cell is
    // equal to 0, "" and FALSE.
    private static int order(Value left, Value right) {
        Value first = left instanceof Value.Blank ? emptyLike(right) : left;
        Value second = right instanceof Value.Blank ? emptyLike(first) : right;
        if (first instanceof Value.Num(var a) && second instanceof Value.Num(var b)) {
            return Double.compare(a, b);
        }
        if (first instanceof Value.Text(var a) && second instanceof Value.Text(var b)) {
            return a.compareToIgnoreCase(b);
        }
        if (first instanceof Value.Logical(var a) && second instanceof Value.Logical(var b)) {
            return Boolean.compare(a, b);
        }
        return Integer.compare(rank(first), rank(second));
    }

    private static Value emptyLike(Value other) {
        return switch (other) {
            case Value.Text _ -> new Value.Text("");
            case Value.Logical _ -> new Value.Logical(false);
            default -> new Value.Num(0);
        };
    }

    private static int rank(Value value) {
        return switch (value) {
            case Value.Text _ -> 1;
            case Value.Logical _ -> 2;
            default -> 0;
        };
    }

    double number(Expression expression) {
        return toNumber(value(expression));
    }

    static double toNumber(Value value) {
        return switch (value) {
            case Value.Num(var number) -> number;
            case Value.Blank _ -> 0;
            case Value.Logical(var logical) -> logical ? 1 : 0;
            case Value.Text(var text) -> throw FormulaException.value("\"" + text + "\" is not a number.");
            case Value.Problem problem -> throw new FormulaException(problem);
        };
    }

    boolean logical(Expression expression) {
        Value value = value(expression);
        return value instanceof Value.Logical(var logical) ? logical : toNumber(value) != 0;
    }

    static Value number(double result) {
        if (!Double.isFinite(result)) {
            throw new FormulaException("#NUM!", "The result is not a valid number.");
        }
        // -0.0 would be different from 0 when comparing.
        return new Value.Num(result == 0 ? 0 : result);
    }
}
