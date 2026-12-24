// 067-ExpressionEvaluatorApp.java
// Author: Furkan Yavuz Genç
// Description: An interactive calculator that evaluates expressions, stores
// variables and can show the postfix notation.

import expression.Calculator;
import expression.ExpressionException;
import expression.ShuntingYard;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;
import java.util.Scanner;
import java.util.stream.Collectors;

public class ExpressionEvaluatorApp {

    private static final Calculator calculator = new Calculator();

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        System.out.println("===== EXPRESSION EVALUATOR =====");
        System.out.println("Type an expression, for example: 2 * (3 + 4) ^ 2");
        System.out.println("Variables: x = 5      Postfix: ? 1 + 2 * 3      Others: vars, exit");
        System.out.println("Functions: sqrt abs round sin cos tan ln log min max random");

        while (true) {

            System.out.print("\n> ");

            if (!scanner.hasNextLine()) {
                break;
            }

            String line = scanner.nextLine().trim();

            if (line.equals("exit")) {
                break;
            }

            try {
                execute(line);
            } catch (ExpressionException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }

        System.out.println("Goodbye!");
    }

    private static void execute(String line) {

        if (line.isEmpty()) {
            return;
        }

        if (line.equals("vars")) {
            calculator.variables().forEach((name, value) ->
                    System.out.println("  " + name + " = " + format(value)));
        } else if (line.startsWith("?")) {
            System.out.println("Postfix: " + describe(calculator.toPostfix(line.substring(1))));
        } else if (line.contains("=")) {
            String[] parts = line.split("=", 2);
            String name = parts[0].trim();
            System.out.println(name + " = " + format(calculator.assign(name, parts[1])));
        } else {
            double result = calculator.evaluate(line);
            calculator.variables().put("ans", result);
            System.out.println(format(result));
        }
    }

    private static String describe(List<ShuntingYard.Step> steps) {

        return steps.stream().map(step -> switch (step) {
            case ShuntingYard.Step.Push(double value) -> format(value);
            case ShuntingYard.Step.Load(String name) -> name;
            case ShuntingYard.Step.Apply(var type) -> type.symbol();
            case ShuntingYard.Step.Call(String name, int count) -> name + "/" + count;
        }).collect(Collectors.joining(" "));
    }

    // Twelve digits hide rounding errors such as 0.30000000000000004.
    private static String format(double value) {

        BigDecimal rounded = new BigDecimal(value).round(new MathContext(12)).stripTrailingZeros();

        // Use the short form for normal numbers and 1.5E+30 for huge ones.
        boolean readable = rounded.signum() == 0
                || Math.abs(value) >= 1e-6 && Math.abs(value) < 1e15;
        return readable ? rounded.toPlainString() : rounded.toString();
    }
}
