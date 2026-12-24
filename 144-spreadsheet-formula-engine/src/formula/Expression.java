// 144-Expression.java
// Author: Furkan Yavuz Genç
// Description: The syntax tree of a formula.

package formula;

import sheet.Ref;
import sheet.Value;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public sealed interface Expression {

    record Constant(Value value) implements Expression {
    }

    record Cell(Ref ref) implements Expression {
    }

    // cells: from left to right and from top to bottom
    record Range(List<Ref> cells, int columns) implements Expression {
    }

    record Negative(Expression operand) implements Expression {
    }

    record Percent(Expression operand) implements Expression {
    }

    record Binary(String operator, Expression left, Expression right) implements Expression {
    }

    record Call(Function function, List<Expression> arguments) implements Expression {
    }

    default Set<Ref> sources() {
        Set<Ref> result = new TreeSet<>();
        collect(result);
        return result;
    }

    private void collect(Set<Ref> result) {
        switch (this) {
            case Constant _ -> {
                // Reads no cell
            }
            case Cell(var ref) -> result.add(ref);
            case Range(var cells, _) -> result.addAll(cells);
            case Negative(var operand) -> operand.collect(result);
            case Percent(var operand) -> operand.collect(result);
            case Binary(_, var left, var right) -> {
                left.collect(result);
                right.collect(result);
            }
            case Call(_, var arguments) -> arguments.forEach(argument -> argument.collect(result));
        }
    }
}
