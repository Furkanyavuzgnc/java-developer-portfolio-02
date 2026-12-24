// 067-Calculator.java
// Author: Furkan Yavuz Genç
// Description: The last step: calculates postfix steps with a stack. It also
// stores variables and knows the functions.

package expression;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.ToDoubleFunction;

public class Calculator {

    // The number of arguments is -1 when a function accepts one or more.
    private record Function(int arguments, ToDoubleFunction<double[]> body) {
    }

    private static final Map<String, Function> FUNCTIONS = Map.ofEntries(
            Map.entry("sqrt", new Function(1, x -> Math.sqrt(x[0]))),
            Map.entry("abs", new Function(1, x -> Math.abs(x[0]))),
            Map.entry("round", new Function(1, x -> Math.rint(x[0]))),
            Map.entry("sin", new Function(1, x -> Math.sin(x[0]))),
            Map.entry("cos", new Function(1, x -> Math.cos(x[0]))),
            Map.entry("tan", new Function(1, x -> Math.tan(x[0]))),
            Map.entry("ln", new Function(1, x -> Math.log(x[0]))),
            Map.entry("log", new Function(1, x -> Math.log10(x[0]))),
            Map.entry("random", new Function(0, x -> Math.random())),
            Map.entry("min", new Function(-1, x -> Arrays.stream(x).min().orElseThrow())),
            Map.entry("max", new Function(-1, x -> Arrays.stream(x).max().orElseThrow())));

    private final Map<String, Double> variables = new TreeMap<>(Map.of("pi", Math.PI, "e", Math.E));

    public Map<String, Double> variables() {
        return variables;
    }

    public double evaluate(String text) {
        return run(toPostfix(text));
    }

    public List<ShuntingYard.Step> toPostfix(String text) {
        return new ShuntingYard().convert(new Tokenizer(text).tokenize());
    }

    // Assign the result of an expression, for example x = 2 * pi.
    public double assign(String name, String text) {

        if (!name.matches("[\\p{L}_][\\p{L}_0-9]*")) {
            throw new ExpressionException("'" + name + "' is not a valid variable name.");
        }
        if (name.equals("pi") || name.equals("e") || FUNCTIONS.containsKey(name)) {
            throw new ExpressionException("'" + name + "' is reserved and cannot be changed.");
        }

        double value = evaluate(text);
        variables.put(name, value);
        return value;
    }

    private double run(List<ShuntingYard.Step> steps) {

        Deque<Double> stack = new ArrayDeque<>();

        for (ShuntingYard.Step step : steps) {
            switch (step) {
                case ShuntingYard.Step.Push(double value) -> stack.push(value);
                case ShuntingYard.Step.Load(String name) -> stack.push(readVariable(name));
                case ShuntingYard.Step.Apply(OperatorType type) -> {

                    // The right operand was pushed last, so it comes first.
                    double right = stack.pop();
                    double left = type == OperatorType.NEGATE ? 0 : stack.pop();
                    stack.push(type.apply(left, right));
                }
                case ShuntingYard.Step.Call(String name, int count) -> stack.push(call(name, count, stack));
            }
        }

        double result = stack.pop();

        if (!Double.isFinite(result)) {
            throw new ExpressionException("The result is not a real number.");
        }

        return result;
    }

    private double readVariable(String name) {

        Double value = variables.get(name);

        if (value == null) {
            throw new ExpressionException("Unknown variable '" + name + "'.");
        }

        return value;
    }

    private double call(String name, int count, Deque<Double> stack) {

        Function function = FUNCTIONS.get(name);

        if (function == null) {
            throw new ExpressionException("Unknown function '" + name + "'.");
        }
        if (function.arguments() != count && (function.arguments() != -1 || count == 0)) {
            throw new ExpressionException("Wrong number of arguments for '" + name + "'.");
        }

        double[] arguments = new double[count];

        for (int i = count - 1; i >= 0; i--) {
            arguments[i] = stack.pop();
        }

        return function.body().applyAsDouble(arguments);
    }
}
