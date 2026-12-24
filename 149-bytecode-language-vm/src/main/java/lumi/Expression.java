// 149-Expression.java
// Author: Furkan Yavuz Genç
// Description: The parts of the syntax tree that have a value.

package lumi;

import java.util.List;

sealed interface Expression {

    int line();

    record Literal(Object value, int line) implements Expression {
    }

    record Variable(String name, int line) implements Expression {
    }

    record Assign(String name, Expression value, int line) implements Expression {
    }

    record Negate(Expression operand, int line) implements Expression {
    }

    record Not(Expression operand, int line) implements Expression {
    }

    record Binary(OpCode operator, Expression left, Expression right, int line) implements Expression {
    }

    // The right side is only calculated if the left side does not decide.
    record Logical(boolean and, Expression left, Expression right, int line) implements Expression {
    }

    record Call(Expression function, List<Expression> arguments, int line) implements Expression {
    }

    record ListOf(List<Expression> items, int line) implements Expression {
    }

    record Index(Expression target, Expression index, int line) implements Expression {
    }

    record SetIndex(Expression target, Expression index, Expression value, int line) implements Expression {
    }

    record Function(String name, List<String> parameters, List<Statement> body, int line) implements Expression {
    }
}
