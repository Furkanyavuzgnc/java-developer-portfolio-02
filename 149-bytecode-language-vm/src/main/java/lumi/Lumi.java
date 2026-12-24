// 149-Lumi.java
// Author: Furkan Yavuz Genç
// Description: The public API: runs programs and keeps the global variables.

package lumi;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public final class Lumi {

    private static final int MAX_RANGE = 10_000_000;

    private final Globals globals = new Globals();
    private final Machine machine = new Machine(globals);
    private final boolean optimize;

    // output: receives every line that the program prints
    public Lumi(Consumer<String> output) {
        this(output, true);
    }

    Lumi(Consumer<String> output, boolean optimize) {
        this.optimize = optimize;
        define("print", -1, arguments -> {
            output.accept(arguments.stream().map(Values::toText).collect(Collectors.joining(" ")));
            return null;
        });
        define("len", 1, arguments -> (double) Machine.length(arguments.getFirst()));
        define("push", 2, arguments -> {
            Machine.list(arguments.get(0)).add(arguments.get(1));
            return arguments.get(0);
        });
        define("pop", 1, arguments -> {
            List<Object> list = Machine.list(arguments.getFirst());
            if (list.isEmpty()) {
                throw new IllegalArgumentException("The list is empty.");
            }
            return list.removeLast();
        });
        define("range", 2, arguments -> {
            double from = number(arguments.get(0));
            double to = number(arguments.get(1));
            if (to - from > MAX_RANGE) {
                throw new IllegalArgumentException("The range is too large.");
            }
            List<Object> list = new ArrayList<>();
            for (double i = from; i < to; i++) {
                list.add(i);
            }
            return list;
        });
        define("text", 1, arguments -> Values.toText(arguments.getFirst()));
        define("number", 1, arguments -> {
            String text = Values.toText(arguments.getFirst()).strip();
            return text.matches("-?\\d+(\\.\\d+)?") ? Double.parseDouble(text) : null;
        });
        define("type", 1, arguments -> Values.typeName(arguments.getFirst()));
        define("sqrt", 1, arguments -> Math.sqrt(number(arguments.getFirst())));
        define("floor", 1, arguments -> Math.floor(number(arguments.getFirst())));
        define("clock", 0, _ -> System.nanoTime() / 1e6);
    }

    private static double number(Object value) {
        if (value instanceof Double number) {
            return number;
        }
        throw new IllegalArgumentException("Expected a number, but got " + Values.typeName(value) + ".");
    }

    private void define(String name, int parameters, NativeFunction.Body body) {
        globals.define(globals.number(name), new NativeFunction(name, parameters, body));
    }

    // Returns the value of the last expression as a text, or null for nil.
    public String run(String source) {
        Object result = machine.run(compile(source));
        return result == null ? null : Values.toText(result);
    }

    public String disassemble(String source) {
        return compile(source).disassemble(globals);
    }

    private Code compile(String source) {
        return Compiler.compile(Parser.parse(source), globals, optimize);
    }
}
