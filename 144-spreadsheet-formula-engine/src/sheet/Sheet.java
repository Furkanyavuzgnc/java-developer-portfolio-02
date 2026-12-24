// 144-Sheet.java
// Author: Furkan Yavuz Genç
// Description: All cells. If one changes, exactly the cells that depend on
// it are calculated again.

package sheet;

import formula.Evaluator;
import formula.Expression;
import formula.FormulaException;
import formula.Parser;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;

public final class Sheet {

    // expression: null if the cell contains no formula
    // sources: the cells that the formula reads
    private static final class Cell {

        private final String input;
        private final Expression expression;
        private final Set<Ref> sources;
        private Value value;

        private Cell(String input, Expression expression, Set<Ref> sources, Value value) {
            this.input = input;
            this.expression = expression;
            this.sources = sources;
            this.value = value;
        }
    }

    private static final Value CYCLE = new Value.Problem("#CYCLE!", "The formula depends on its own result.");

    private final Map<Ref, Cell> cells = new HashMap<>();

    // The other direction of "sources": which formulas read this cell?
    private final Map<Ref, Set<Ref>> readers = new HashMap<>();

    private int calculations;

    // What the user has typed
    public String input(Ref ref) {
        Cell cell = cells.get(ref);
        return cell == null ? "" : cell.input;
    }

    public Value value(Ref ref) {
        Cell cell = cells.get(ref);
        return cell == null ? Value.BLANK : cell.value;
    }

    public Map<Ref, String> inputs() {
        Map<Ref, String> result = new TreeMap<>();
        cells.forEach((ref, cell) -> result.put(ref, cell.input));
        return result;
    }

    // How many formulas have been calculated since the start?
    public int calculations() {
        return calculations;
    }

    public void set(Ref ref, String input) {
        setAll(Map.of(ref, input));
    }

    // Several changes together need only one calculation. Returns the previous
    // inputs, which can be used to undo the change.
    public Map<Ref, String> setAll(Map<Ref, String> inputs) {

        Map<Ref, String> before = new HashMap<>();

        inputs.forEach((ref, input) -> {
            before.put(ref, input(ref));
            replace(ref, input);
        });

        recalculate(inputs.keySet());
        return before;
    }

    private void replace(Ref ref, String input) {

        Cell old = cells.remove(ref);

        if (old != null) {
            for (Ref source : old.sources) {
                Set<Ref> set = readers.get(source);
                set.remove(ref);
                if (set.isEmpty()) {
                    readers.remove(source);
                }
            }
        }

        if (!input.isBlank()) {
            Cell cell = createCell(input);
            cells.put(ref, cell);
            for (Ref source : cell.sources) {
                readers.computeIfAbsent(source, _ -> new HashSet<>()).add(ref);
            }
        }
    }

    private static Cell createCell(String input) {

        if (!input.startsWith("=")) {
            return new Cell(input, null, Set.of(), parseConstant(input));
        }

        try {
            Expression expression = Parser.parse(input.substring(1));
            return new Cell(input, expression, expression.sources(), Value.BLANK);
        } catch (FormulaException e) {
            return new Cell(input, null, Set.of(), e.problem());
        }
    }

    // An apostrophe at the beginning means: this is a text, also if it looks
    // like a number, for example '007.
    private static Value parseConstant(String input) {

        String text = input.strip();

        if (text.startsWith("'")) {
            return new Value.Text(text.substring(1));
        }
        if (text.equalsIgnoreCase("true") || text.equalsIgnoreCase("false")) {
            return new Value.Logical(text.equalsIgnoreCase("true"));
        }
        if (text.matches("[+-]?(\\d+(\\.\\d*)?|\\.\\d+)([eE][+-]?\\d{1,4})?")) {
            double number = Double.parseDouble(text);
            if (Double.isFinite(number)) {
                return new Value.Num(number);
            }
        }

        return new Value.Text(input);
    }

    /*
     * 1. Find all formulas that depend on the changed cells, also indirectly.
     * 2. Calculate a formula only when all of its sources are finished
     *    (topological order, Kahn's algorithm).
     * 3. If some formulas never get ready, there is a cycle. Its cells get an
     *    error, and the calculation goes on with the cells behind it.
     */
    private void recalculate(Set<Ref> changed) {

        Set<Ref> affected = new LinkedHashSet<>(changed);
        Deque<Ref> queue = new ArrayDeque<>(changed);

        while (!queue.isEmpty()) {
            for (Ref reader : readers.getOrDefault(queue.poll(), Set.of())) {
                if (affected.add(reader)) {
                    queue.add(reader);
                }
            }
        }

        Map<Ref, Integer> missing = new HashMap<>();

        for (Ref ref : affected) {
            for (Ref reader : readers.getOrDefault(ref, Set.of())) {
                missing.merge(reader, 1, Integer::sum);
            }
        }

        for (Ref ref : affected) {
            if (!missing.containsKey(ref)) {
                queue.add(ref);
            }
        }

        calculateAll(queue, missing);

        Set<Ref> waiting = new HashSet<>();
        missing.forEach((ref, count) -> {
            if (count > 0) {
                waiting.add(ref);
            }
        });

        if (!waiting.isEmpty()) {
            Set<Ref> cycles = findCycles(waiting);
            // Below zero, so that these cells never become ready.
            cycles.forEach(ref -> missing.put(ref, -1));
            for (Ref ref : cycles) {
                cells.get(ref).value = CYCLE;
                for (Ref reader : readers.get(ref)) {
                    if (missing.merge(reader, -1, Integer::sum) == 0) {
                        queue.add(reader);
                    }
                }
            }
            calculateAll(queue, missing);
        }
    }

    private void calculateAll(Deque<Ref> queue, Map<Ref, Integer> missing) {
        while (!queue.isEmpty()) {
            Ref ref = queue.poll();
            Cell cell = cells.get(ref);
            if (cell != null && cell.expression != null) {
                cell.value = Evaluator.evaluate(cell.expression, this::value);
                calculations++;
            }
            for (Ref reader : readers.getOrDefault(ref, Set.of())) {
                if (missing.merge(reader, -1, Integer::sum) == 0) {
                    queue.add(reader);
                }
            }
        }

    }

    // A cell that waits is not always a part of a cycle: it can also read a
    // cell of a cycle. The cells of the same cycle can be reached from each
    // other in both directions.
    private Set<Ref> findCycles(Set<Ref> waiting) {

        Set<Ref> result = new HashSet<>();

        for (Ref start : waiting) {
            if (!result.contains(start)) {
                Set<Ref> forward = reachable(start, waiting, ref -> readers.getOrDefault(ref, Set.of()));
                if (forward.contains(start)) {
                    result.addAll(reachable(start, forward, ref -> cells.get(ref).sources));
                }
            }
        }

        return result;
    }

    // The start itself is only included if there is a way back to it.
    private static Set<Ref> reachable(Ref start, Set<Ref> allowed, Function<Ref, Set<Ref>> neighbors) {

        Set<Ref> result = new HashSet<>();
        Deque<Ref> queue = new ArrayDeque<>(List.of(start));

        while (!queue.isEmpty()) {
            for (Ref neighbor : neighbors.apply(queue.poll())) {
                if (allowed.contains(neighbor) && result.add(neighbor)) {
                    queue.add(neighbor);
                }
            }
        }

        return result;
    }
}
