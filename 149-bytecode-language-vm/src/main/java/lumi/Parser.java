// 149-Parser.java
// Author: Furkan Yavuz Genç
// Description: Builds the syntax tree.

package lumi;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class Parser {

    // Protects the parser and the compiler from a stack overflow.
    private static final int MAX_DEPTH = 200;
    private static final int MAX_CHAIN = 1_000;

    // Operators with their strength. A stronger operator is executed first.
    private record Operator(int strength, OpCode code) {
    }

    private static final Map<String, Operator> OPERATORS = Map.ofEntries(
            Map.entry("==", new Operator(1, OpCode.EQUAL)), Map.entry("!=", new Operator(1, OpCode.NOT_EQUAL)),
            Map.entry("<", new Operator(2, OpCode.LESS)), Map.entry("<=", new Operator(2, OpCode.LESS_EQUAL)),
            Map.entry(">", new Operator(2, OpCode.GREATER)), Map.entry(">=", new Operator(2, OpCode.GREATER_EQUAL)),
            Map.entry("+", new Operator(3, OpCode.ADD)), Map.entry("-", new Operator(3, OpCode.SUBTRACT)),
            Map.entry("*", new Operator(4, OpCode.MULTIPLY)), Map.entry("/", new Operator(4, OpCode.DIVIDE)),
            Map.entry("%", new Operator(4, OpCode.REMAINDER)));

    private final List<Token> tokens;
    private int position;
    private int depth;
    private int functions;
    private int loops;

    private Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    static List<Statement> parse(String source) {
        Parser parser = new Parser(Lexer.tokenize(source));
        List<Statement> statements = new ArrayList<>();
        while (parser.current().type() != Token.Type.END) {
            statements.add(parser.statement());
        }
        return statements;
    }

    // ----- Tokens -----

    private Token current() {
        return tokens.get(position);
    }

    private Token next() {
        return tokens.get(position++);
    }

    private int line() {
        return current().line();
    }

    private boolean skip(String text) {
        if (current().is(text)) {
            position++;
            return true;
        }
        return false;
    }

    private void expect(String text) {
        if (!skip(text)) {
            throw error("Expected " + text + " but found " + current().text());
        }
    }

    private String expectName() {
        if (current().type() != Token.Type.NAME) {
            throw error("Expected a name but found " + current().text());
        }
        return next().text();
    }

    private LumiException error(String message) {
        return new LumiException(line(), message);
    }

    private void enter() {
        if (++depth > MAX_DEPTH) {
            throw error("The program is nested too deeply.");
        }
    }

    // ----- Statements -----

    private Statement statement() {
        enter();
        Statement result = simpleStatement();
        depth--;
        return result;
    }

    private Statement simpleStatement() {

        int line = line();

        if (skip("let")) {
            String name = expectName();
            Expression value = skip("=") ? expression() : new Expression.Literal(null, line);
            endOfStatement();
            return new Statement.Let(name, value, line);
        }
        if (current().is("fn") && tokens.get(position + 1).type() == Token.Type.NAME) {
            position++;
            return new Statement.Define(function(expectName(), line), line);
        }
        if (current().is("{")) {
            return new Statement.Block(block(), line);
        }
        if (skip("if")) {
            Expression condition = expression();
            Statement then = new Statement.Block(block(), line);
            if (!skip("else")) {
                return new Statement.If(condition, then, null, line);
            }
            return new Statement.If(condition, then, current().is("if") ? statement()
                    : new Statement.Block(block(), line()), line);
        }
        if (skip("while")) {
            return new Statement.While(expression(), loopBody(), line);
        }
        if (skip("for")) {
            String name = expectName();
            expect("in");
            return new Statement.For(name, expression(), loopBody(), line);
        }
        if (current().is("break") || current().is("continue")) {
            if (loops == 0) {
                throw error(current().text() + " is only possible in a loop.");
            }
            boolean end = next().is("break");
            endOfStatement();
            return end ? new Statement.Break(line) : new Statement.Continue(line);
        }
        if (skip("return")) {
            if (functions == 0) {
                throw new LumiException(line, "return is only possible in a function.");
            }
            Expression value = current().is(";") || current().is("}") ? new Expression.Literal(null, line)
                    : expression();
            endOfStatement();
            return new Statement.Return(value, line);
        }

        Expression expression = expression();
        endOfStatement();
        return new Statement.Evaluate(expression, line);
    }

    // The semicolon is optional before } and at the end of the program.
    private void endOfStatement() {
        if (!current().is("}") && current().type() != Token.Type.END) {
            expect(";");
        }
    }

    private Statement loopBody() {
        int line = line();
        loops++;
        List<Statement> body = block();
        loops--;
        return new Statement.Block(body, line);
    }

    private List<Statement> block() {
        expect("{");
        List<Statement> statements = new ArrayList<>();
        while (!skip("}")) {
            if (current().type() == Token.Type.END) {
                throw error("Expected } but found the end of the program.");
            }
            statements.add(statement());
        }
        return statements;
    }

    private Expression.Function function(String name, int line) {

        List<String> parameters = new ArrayList<>();
        expect("(");

        if (!skip(")")) {
            do {
                String parameter = expectName();
                if (parameters.contains(parameter)) {
                    throw error("The parameter " + parameter + " exists twice.");
                }
                parameters.add(parameter);
            } while (skip(","));
            expect(")");
        }

        // "break" must not leave a loop outside of the function.
        int outerLoops = loops;
        loops = 0;
        functions++;
        List<Statement> body = block();
        functions--;
        loops = outerLoops;
        return new Expression.Function(name, parameters, body, line);
    }

    // ----- Expressions -----

    private Expression expression() {

        enter();
        int line = line();
        Expression left = or();

        if (skip("=")) {
            Expression value = expression();
            left = switch (left) {
                case Expression.Variable(var name, _) -> new Expression.Assign(name, value, line);
                case Expression.Index(var target, var index, _) ->
                        new Expression.SetIndex(target, index, value, line);
                default -> throw new LumiException(line, "It is not possible to assign a value here.");
            };
        }

        depth--;
        return left;
    }

    private Expression or() {
        Expression left = and();
        for (int count = 0; current().is("or"); count++) {
            checkChain(count);
            int line = next().line();
            left = new Expression.Logical(false, left, and(), line);
        }
        return left;
    }

    private Expression and() {
        Expression left = binary(1);
        for (int count = 0; current().is("and"); count++) {
            checkChain(count);
            int line = next().line();
            left = new Expression.Logical(true, left, binary(1), line);
        }
        return left;
    }

    // Precedence climbing: reads all operators that are at least this strong.
    private Expression binary(int strength) {

        Expression left = unary();

        for (int count = 0; ; count++) {
            Operator operator = current().type() == Token.Type.SYMBOL ? OPERATORS.get(current().text()) : null;
            if (operator == null || operator.strength < strength) {
                return left;
            }
            checkChain(count);
            int line = next().line();
            left = new Expression.Binary(operator.code, left, binary(operator.strength + 1), line);
        }
    }

    private void checkChain(int count) {
        if (count > MAX_CHAIN) {
            throw error("This expression is too long.");
        }
    }

    private Expression unary() {
        int line = line();
        if (current().is("-") || current().is("not")) {
            enter();
            boolean minus = next().is("-");
            Expression operand = unary();
            depth--;
            return minus ? new Expression.Negate(operand, line) : new Expression.Not(operand, line);
        }
        return postfix();
    }

    // f(1)(2)[3] ...
    private Expression postfix() {

        Expression result = simple();

        for (int count = 0; ; count++) {
            checkChain(count);
            int line = line();
            if (skip("(")) {
                result = new Expression.Call(result, list(")"), line);
            } else if (skip("[")) {
                Expression index = expression();
                expect("]");
                result = new Expression.Index(result, index, line);
            } else {
                return result;
            }
        }
    }

    private List<Expression> list(String end) {
        List<Expression> items = new ArrayList<>();
        while (!skip(end)) {
            items.add(expression());
            if (!current().is(end)) {
                expect(",");
            }
        }
        return items;
    }

    private Expression simple() {

        Token token = next();
        int line = token.line();

        switch (token.type()) {
            case NUMBER -> {
                return new Expression.Literal(Double.parseDouble(token.text()), line);
            }
            case TEXT -> {
                return new Expression.Literal(token.text(), line);
            }
            case NAME -> {
                return new Expression.Variable(token.text(), line);
            }
            default -> {
                // See below
            }
        }

        if (token.is("true") || token.is("false")) {
            return new Expression.Literal(token.is("true"), line);
        }
        if (token.is("nil")) {
            return new Expression.Literal(null, line);
        }
        if (token.is("(")) {
            Expression result = expression();
            expect(")");
            // (a) = 1 is not allowed, but (a)[0] = 1 is.
            return result instanceof Expression.Variable && current().is("=")
                    ? new Expression.Logical(true, result, result, line) : result;
        }
        if (token.is("[")) {
            return new Expression.ListOf(list("]"), line);
        }
        if (token.is("fn")) {
            return function("anonymous", line);
        }

        position--;
        throw error("Unexpected: " + token.text());
    }
}
