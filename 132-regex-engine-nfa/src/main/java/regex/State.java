// 132-State.java
// Author: Furkan Yavuz Genç
// Description: A state of the automaton.

package regex;

import regex.Expression.Assertion;

sealed interface State {

    // Consumes one character. This is the only state that moves forward.
    record Read(CharSet set, int next) implements State {
    }

    // Continues at two places at the same time. The first one is preferred.
    record Split(int first, int second) implements State {
    }

    record Jump(int next) implements State {
    }

    // Remembers the current position, for the start or the end of a group.
    record Save(int slot, int next) implements State {
    }

    record Check(Assertion.Kind kind, int next) implements State {
    }

    record Accept() implements State {
    }
}
