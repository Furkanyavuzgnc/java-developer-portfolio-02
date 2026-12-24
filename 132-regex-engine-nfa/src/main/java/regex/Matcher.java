// 132-Matcher.java
// Author: Furkan Yavuz Genç
// Description: Runs the automaton. All possible ways are followed at the
// same time.

package regex;

import regex.Expression.Assertion;
import regex.State.Accept;
import regex.State.Check;
import regex.State.Jump;
import regex.State.Read;
import regex.State.Save;
import regex.State.Split;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

/*
 * Most engines try one way after the other and go back after a mistake. Every
 * a? in a pattern can double the number of ways, so 80 of them can take longer
 * than the age of the universe.
 *
 * This engine keeps a list of all states that are possible after each
 * character. A state is in the list at most once, so the time is limited by
 * (length of the text) x (number of states) for every pattern.
 */
final class Matcher {

    // A way through the automaton with the positions of its groups. The order
    // in the list is the priority.
    private record Way(int state, int[] slots) {
    }

    private static final class Ways {

        private final Way[] list;
        private int count;

        private Ways(int states) {
            list = new Way[states];
        }
    }

    private final List<State> states;
    private final int slotCount;
    private final CharSequence text;

    // The last step in which a state was added. This replaces clearing a set.
    private final long[] visited;
    private long step;

    Matcher(List<State> states, int slotCount, CharSequence text) {
        this.states = states;
        this.slotCount = slotCount;
        this.text = text;
        this.visited = new long[states.size()];
    }

    // Returns start and end of all groups, or null. "whole": the match must
    // begin at "from" and must reach the end of the text.
    int[] run(int from, boolean whole) {

        Ways current = new Ways(states.size());
        Ways next = new Ways(states.size());
        int[] result = null;
        step++;

        for (int position = from; position <= text.length(); position++) {

            // A match can begin at every position until one is found. Earlier
            // starts are already in the list and have a higher priority.
            if (result == null && (!whole || position == from)) {
                int[] empty = new int[slotCount];
                Arrays.fill(empty, -1);
                follow(0, position, empty, current);
            }
            if (current.count == 0 && (result != null || whole)) {
                break;
            }

            step++;

            for (int i = 0; i < current.count; i++) {

                Way way = current.list[i];
                State state = states.get(way.state());

                if (state instanceof Read(var set, var target)) {
                    if (position < text.length() && set.contains(text.charAt(position))) {
                        follow(target, position + 1, way.slots(), next);
                    }
                } else if (!whole || position == text.length()) {
                    // Accept: all following ways have a lower priority.
                    result = way.slots();
                    break;
                }
            }

            Ways swap = current;
            current = next;
            next = swap;
            next.count = 0;
        }

        return result;
    }

    // Follows all states that need no character. An own stack is used, because
    // large patterns would overflow the stack of the thread.
    private void follow(int start, int position, int[] startSlots, Ways target) {

        Deque<Way> stack = new ArrayDeque<>();
        stack.push(new Way(start, startSlots));

        while (!stack.isEmpty()) {

            Way way = stack.pop();
            int index = way.state();

            // Another way with a higher priority was already here.
            if (visited[index] == step) {
                continue;
            }

            visited[index] = step;

            switch (states.get(index)) {
                case Read _, Accept _ -> target.list[target.count++] = way;
                case Jump(var next) -> stack.push(new Way(next, way.slots()));
                case Split(var first, var second) -> {
                    // The first one must be on top of the stack.
                    stack.push(new Way(second, way.slots()));
                    stack.push(new Way(first, way.slots()));
                }
                case Save(var slot, var next) -> {
                    int[] slots = way.slots().clone();
                    slots[slot] = position;
                    stack.push(new Way(next, slots));
                }
                case Check(var kind, var next) -> {
                    if (isTrue(kind, position)) {
                        stack.push(new Way(next, way.slots()));
                    }
                }
            }
        }
    }

    private boolean isTrue(Assertion.Kind kind, int position) {
        return switch (kind) {
            case START -> position == 0;
            case END -> position == text.length();
            case WORD_BORDER -> isWord(position - 1) != isWord(position);
            case NO_WORD_BORDER -> isWord(position - 1) == isWord(position);
        };
    }

    private boolean isWord(int position) {
        return position >= 0 && position < text.length() && CharSet.WORD.contains(text.charAt(position));
    }
}
