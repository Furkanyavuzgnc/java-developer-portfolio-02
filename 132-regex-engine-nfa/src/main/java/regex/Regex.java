// 132-Regex.java
// Author: Furkan Yavuz Genç
// Description: The public interface of the library. Objects of this class
// can be used by many threads.

package regex;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public final class Regex {

    private final String pattern;
    private final List<State> states;
    private final int slotCount;

    private Regex(String pattern) {
        Parser parser = new Parser(pattern);
        this.pattern = pattern;
        this.states = Compiler.compile(parser.parse());
        this.slotCount = 2 * (parser.groupCount() + 1);
    }

    public static Regex compile(String pattern) {
        return new Regex(pattern);
    }

    // Does the pattern describe the complete text?
    public Optional<Match> match(CharSequence text) {
        return result(text, new Matcher(states, slotCount, text).run(0, true));
    }

    public boolean matches(CharSequence text) {
        return match(text).isPresent();
    }

    // The first place in the text that fits.
    public Optional<Match> find(CharSequence text) {
        return result(text, new Matcher(states, slotCount, text).run(0, false));
    }

    public List<Match> findAll(CharSequence text) {

        List<Match> matches = new ArrayList<>();
        Matcher matcher = new Matcher(states, slotCount, text);
        int position = 0;

        while (position <= text.length()) {

            int[] slots = matcher.run(position, false);

            if (slots == null) {
                break;
            }

            matches.add(new Match(text, slots));
            // After an empty match, go on by one character. Otherwise the same
            // match would be found forever.
            position = slots[1] > slots[0] ? slots[1] : slots[1] + 1;
        }

        return matches;
    }

    public String replaceAll(String text, Function<Match, String> replacement) {

        StringBuilder result = new StringBuilder();
        int position = 0;

        for (Match match : findAll(text)) {
            result.append(text, position, match.start()).append(replacement.apply(match));
            position = match.end();
        }

        return result.append(text, position, text.length()).toString();
    }

    private static Optional<Match> result(CharSequence text, int[] slots) {
        return Optional.ofNullable(slots).map(value -> new Match(text, value));
    }

    // One line for each state of the automaton.
    public List<String> describe() {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < states.size(); i++) {
            lines.add(String.format("%3d: %s", i, switch (states.get(i)) {
                case State.Read(var set, var next) -> "read " + set + " -> " + next;
                case State.Split(var first, var second) -> "split -> " + first + " or " + second;
                case State.Jump(var next) -> "jump -> " + next;
                case State.Save(var slot, var next) ->
                        (slot % 2 == 0 ? "start" : "end") + " of group " + slot / 2 + " -> " + next;
                case State.Check(var kind, var next) -> "check " + kind + " -> " + next;
                case State.Accept() -> "accept";
            }));
        }
        return lines;
    }

    @Override
    public String toString() {
        return pattern;
    }
}
