// 132-Compiler.java
// Author: Furkan Yavuz Genç
// Description: Converts the syntax tree to an automaton (NFA) with the
// construction of Ken Thompson.

package regex;

import regex.Expression.Assertion;
import regex.Expression.Chars;
import regex.Expression.Choice;
import regex.Expression.Group;
import regex.Expression.Repeat;
import regex.Expression.Sequence;
import regex.State.Accept;
import regex.State.Check;
import regex.State.Jump;
import regex.State.Read;
import regex.State.Save;
import regex.State.Split;

import java.util.ArrayList;
import java.util.List;

/*
 * a*   0: split 1, 3        a|b   0: split 1, 3
 *      1: read a            1: read a
 *      2: jump 0            2: jump 4
 *      3: ...               3: read b
 *                           4: ...
 */
final class Compiler {

    // ((a{1000}){1000}){1000} would need a billion states.
    private static final int MAX_STATES = 50_000;

    private final List<State> states = new ArrayList<>();

    private Compiler() {
    }

    static List<State> compile(Expression expression) {
        Compiler compiler = new Compiler();
        compiler.add(new Group(0, expression), true);
        compiler.states.add(new Accept());
        return List.copyOf(compiler.states);
    }

    private int next() {
        return states.size();
    }

    private void emit(State state) {
        if (states.size() >= MAX_STATES) {
            throw new RegexSyntaxException("The pattern is too large", 0);
        }
        states.add(state);
    }

    private void add(Expression expression, boolean whole) {
        switch (expression) {
            case Chars(var set) -> emit(new Read(set, next() + 1));
            case Sequence(var parts) -> parts.forEach(part -> add(part, false));
            case Assertion(var kind) -> emit(new Check(kind, next() + 1));
            case Group(var number, var body) -> {
                if (number == 0 && !whole) {
                    add(body, false);
                } else {
                    emit(new Save(2 * number, next() + 1));
                    add(body, false);
                    emit(new Save(2 * number + 1, next() + 1));
                }
            }
            case Choice(var alternatives) -> addChoice(alternatives);
            case Repeat repeat -> addRepeat(repeat);
        }
    }

    // The targets are not known yet, so the states are replaced at the end.
    private void addChoice(List<Expression> alternatives) {

        List<Integer> jumps = new ArrayList<>();

        for (int i = 0; i < alternatives.size(); i++) {

            boolean last = i == alternatives.size() - 1;
            int split = next();

            if (!last) {
                emit(new Jump(0));
            }

            add(alternatives.get(i), false);

            if (!last) {
                jumps.add(next());
                emit(new Jump(0));
                states.set(split, new Split(split + 1, next()));
            }
        }

        for (int jump : jumps) {
            states.set(jump, new Jump(next()));
        }
    }

    // a{2,4} becomes aa(a(a)?)?
    private void addRepeat(Repeat repeat) {

        for (int i = 0; i < repeat.min(); i++) {
            add(repeat.body(), false);
        }

        if (repeat.max() == Repeat.UNLIMITED) {
            int split = next();
            emit(new Jump(0));
            add(repeat.body(), false);
            emit(new Jump(split));
            states.set(split, split(repeat.greedy(), split + 1, next()));
            return;
        }

        List<Integer> splits = new ArrayList<>();

        for (int i = repeat.min(); i < repeat.max(); i++) {
            splits.add(next());
            emit(new Jump(0));
            add(repeat.body(), false);
        }
        for (int split : splits) {
            states.set(split, split(repeat.greedy(), split + 1, next()));
        }
    }

    private static Split split(boolean greedy, int body, int end) {
        return greedy ? new Split(body, end) : new Split(end, body);
    }
}
