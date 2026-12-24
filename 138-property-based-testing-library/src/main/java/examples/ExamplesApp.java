// 138-ExamplesApp.java
// Author: Furkan Yavuz Genç
// Description: Finds the mistakes in the example code.

package examples;

import property.Generator;
import property.Generators;
import property.Pair;
import property.Property;
import property.Result;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Objects;
import java.util.Queue;

public class ExamplesApp {

    // A call of the ring buffer. A sequence of calls is only a list of values,
    // so it can be generated and simplified like everything else.
    sealed interface Command {

        record Add(int value) implements Command {
        }

        record Remove() implements Command {
        }
    }

    public static void main(String[] args) {

        System.out.println("===== PROPERTY-BASED TESTING =====");

        Generator<List<Integer>> lists = Generators.lists(Generators.integers(), 0, 50);

        report("Reversing a list twice changes nothing",
                Property.forAll(lists, list -> list.reversed().reversed().equals(list)));

        report("The average of two numbers is between them",
                Property.forAll(Pair.of(Generators.integers(), Generators.integers()), pair -> {
                    int average = BuggyCode.average(pair.first(), pair.second());
                    return average >= Math.min(pair.first(), pair.second())
                            && average <= Math.max(pair.first(), pair.second());
                }));

        report("Sorting keeps the number of elements",
                Property.forAll(lists, list -> BuggyCode.sort(list).size() == list.size()));

        report("Expanding a compressed text gives the original text",
                Property.forAll(Generators.strings(40), text ->
                        BuggyCode.expand(BuggyCode.compress(text)).equals(text)));

        Generator<Command> commands = Generators.oneOf(
                Generators.integers(0, 9).map(Command.Add::new),
                Generators.of(new Command.Remove()));

        report("A ring buffer with 3 places behaves like the queue of the JDK",
                Property.check(Generators.lists(commands, 0, 60), ExamplesApp::compareWithQueue));
    }

    // Model-based testing: do the same with a simple class that is correct.
    private static void compareWithQueue(List<Command> commands) {

        RingBuffer buffer = new RingBuffer(3);
        Queue<Integer> model = new ArrayDeque<>();

        for (Command command : commands) {
            switch (command) {
                case Command.Add(var value) -> {
                    boolean expected = model.size() < 3 && model.add(value);
                    if (buffer.add(value) != expected) {
                        throw new AssertionError("add: expected " + expected);
                    }
                }
                case Command.Remove() -> {
                    Integer expected = model.poll();
                    Integer actual = buffer.remove();
                    if (!Objects.equals(expected, actual)) {
                        throw new AssertionError("remove: expected " + expected + ", but was " + actual);
                    }
                }
            }
        }
    }

    private static <T> void report(String name, Property<T> property) {
        System.out.println("\n" + name);
        switch (property.runs(1000).run()) {
            case Result.Passed<T>(var runs) -> System.out.println("  OK, " + runs + " tests passed");
            case Result.Failed<T> failed -> System.out.println("  " + failed.describe().replace("\n", "\n  "));
        }
    }
}
