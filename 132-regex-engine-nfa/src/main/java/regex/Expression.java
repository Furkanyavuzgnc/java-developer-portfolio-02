// 132-Expression.java
// Author: Furkan Yavuz Genç
// Description: The syntax tree of a pattern.

package regex;

import java.util.List;

sealed interface Expression {

    record Chars(CharSet set) implements Expression {
    }

    record Sequence(List<Expression> parts) implements Expression {
    }

    // The first alternative that leads to a match wins.
    record Choice(List<Expression> alternatives) implements Expression {
    }

    // max = UNLIMITED for * and +. Greedy repeats prefer as many as possible.
    record Repeat(Expression body, int min, int max, boolean greedy) implements Expression {
        static final int UNLIMITED = -1;
    }

    // number = 0 for groups like (?:...), which are not remembered.
    record Group(int number, Expression body) implements Expression {
    }

    record Assertion(Kind kind) implements Expression {
        enum Kind {
            START, END, WORD_BORDER, NO_WORD_BORDER
        }
    }
}
