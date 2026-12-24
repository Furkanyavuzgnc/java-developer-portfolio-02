// 144-Parser.java
// Author: Furkan Yavuz Genç
// Description: Builds the syntax tree. Every level of precedence has its own
// method.

package formula;

import sheet.Ref;
import sheet.Value;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/*
 * From weak to strong:
 *   = <> < <= > >=     compare
 *   &                  connect texts
 *   + -
 *   * /
 *   ^
 *   -x                 so -2^2 is 4, like in other spreadsheets
 *   x%
 */
public final class Parser {

    // Prevents a stack overflow with thousands of brackets.
    private static final int MAX_LENGTH = 1_000;

    private static final Set<String> COMPARISONS = Set.of("=", "<>", "<", "<=", ">", ">=");

    private final List<Token> tokens;
    private int position;

    private Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    // The formula without the "=" at the beginning
    public static Expression parse(String formula) {

        if (formula.length() > MAX_LENGTH) {
            throw FormulaException.syntax("A formula can have at most " + MAX_LENGTH + " characters.");
        }

        Parser parser = new Parser(Lexer.tokenize(formula));
        Expression result = parser.comparison();

        if (parser.current().type() != Token.Type.END) {
            throw parser.unexpected();
        }

        return result;
    }

    private Token current() {
        return tokens.get(position);
    }

    private Token next() {
        return tokens.get(position++);
    }

    private boolean skip(String symbol) {
        if (current().is(symbol)) {
            position++;
            return true;
        }
        return false;
    }

    private void expect(String symbol) {
        if (!skip(symbol)) {
            throw current().type() == Token.Type.END ? FormulaException.syntax(symbol + " is missing at the end.")
                    : unexpected();
        }
    }

    private FormulaException unexpected() {
        return current().type() == Token.Type.END ? FormulaException.syntax("The formula is not complete.")
                : FormulaException.syntax("Unexpected: " + current().text());
    }

    private Expression comparison() {
        Expression left = connection();
        while (current().type() == Token.Type.SYMBOL && COMPARISONS.contains(current().text())) {
            left = new Expression.Binary(next().text(), left, connection());
        }
        return left;
    }

    private Expression connection() {
        Expression left = sum();
        while (skip("&")) {
            left = new Expression.Binary("&", left, sum());
        }
        return left;
    }

    private Expression sum() {
        Expression left = product();
        while (current().is("+") || current().is("-")) {
            left = new Expression.Binary(next().text(), left, product());
        }
        return left;
    }

    private Expression product() {
        Expression left = power();
        while (current().is("*") || current().is("/")) {
            left = new Expression.Binary(next().text(), left, power());
        }
        return left;
    }

    private Expression power() {
        Expression left = sign();
        while (skip("^")) {
            left = new Expression.Binary("^", left, sign());
        }
        return left;
    }

    private Expression sign() {
        if (skip("-")) {
            return new Expression.Negative(sign());
        }
        return skip("+") ? sign() : percent();
    }

    private Expression percent() {
        Expression result = simple();
        while (skip("%")) {
            result = new Expression.Percent(result);
        }
        return result;
    }

    private Expression simple() {

        if (skip("(")) {
            Expression result = comparison();
            expect(")");
            return result;
        }

        Token token = current();

        switch (token.type()) {
            case NUMBER -> {
                position++;
                return new Expression.Constant(new Value.Num(Double.parseDouble(token.text())));
            }
            case TEXT -> {
                position++;
                String text = token.text().substring(1, token.text().length() - 1).replace("\"\"", "\"");
                return new Expression.Constant(new Value.Text(text));
            }
            case BROKEN_REFERENCE -> throw new FormulaException("#REF!", "The copied reference is outside of the sheet.");
            case REFERENCE -> {
                position++;
                return reference(CellReference.parse(token.text()).ref());
            }
            case NAME -> {
                position++;
                return name(token.text());
            }
            default -> throw unexpected();
        }
    }

    private Expression reference(Ref first) {

        if (!skip(":")) {
            return new Expression.Cell(first);
        }
        if (current().type() != Token.Type.REFERENCE) {
            throw unexpected();
        }

        // B5:A1 means the same as A1:B5.
        Ref second = CellReference.parse(next().text()).ref();
        int left = Math.min(first.column(), second.column());
        int right = Math.max(first.column(), second.column());
        List<Ref> cells = new ArrayList<>();

        for (int row = Math.min(first.row(), second.row()); row <= Math.max(first.row(), second.row()); row++) {
            for (int column = left; column <= right; column++) {
                cells.add(new Ref(column, row));
            }
        }

        return new Expression.Range(cells, right - left + 1);
    }

    private Expression name(String name) {

        if (name.equals("TRUE") || name.equals("FALSE")) {
            return new Expression.Constant(new Value.Logical(name.equals("TRUE")));
        }

        Function function = Function.find(name);
        expect("(");
        List<Expression> arguments = new ArrayList<>();

        if (!skip(")")) {
            do {
                arguments.add(comparison());
            } while (skip(","));
            expect(")");
        }

        if (arguments.size() < function.minimum() || arguments.size() > function.maximum()) {
            throw FormulaException.syntax(name + " has a wrong number of arguments.");
        }

        return new Expression.Call(function, arguments);
    }
}
