// 149-Statement.java
// Author: Furkan Yavuz Genç
// Description: The parts of the syntax tree that do something.

package lumi;

import java.util.List;

sealed interface Statement {

    int line();

    record Let(String name, Expression value, int line) implements Statement {
    }

    // Different from Let: the function can call itself.
    record Define(Expression.Function function, int line) implements Statement {
    }

    record Evaluate(Expression expression, int line) implements Statement {
    }

    record Block(List<Statement> statements, int line) implements Statement {
    }

    // otherwise: null if there is no else
    record If(Expression condition, Statement then, Statement otherwise, int line) implements Statement {
    }

    record While(Expression condition, Statement body, int line) implements Statement {
    }

    record For(String name, Expression items, Statement body, int line) implements Statement {
    }

    record Break(int line) implements Statement {
    }

    record Continue(int line) implements Statement {
    }

    record Return(Expression value, int line) implements Statement {
    }
}
