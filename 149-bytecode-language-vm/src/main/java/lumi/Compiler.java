// 149-Compiler.java
// Author: Furkan Yavuz Genç
// Description: Translates the syntax tree of a function to bytecode.

package lumi;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class Compiler {

    private record Local(String name, int depth) {
    }

    // start: the target of "continue"
    // locals: the number of local variables outside of the body
    private record Loop(int start, int locals, List<Integer> breaks) {
    }

    private final Compiler outer;
    private final String name;
    private final Globals globals;
    private final boolean optimize;

    private int[] instructions = new int[64];
    private int[] lines = new int[64];
    private int size;
    private int line = 1;
    private final List<Object> constants = new ArrayList<>();
    private final Map<Object, Integer> constantNumbers = new HashMap<>();

    // The position in this list is the position on the stack of the machine.
    private final List<Local> locals = new ArrayList<>();
    private final List<Code.Capture> captures = new ArrayList<>();
    private final Deque<Loop> loops = new ArrayDeque<>();
    private int depth;

    private Compiler(Compiler outer, String name, Globals globals, boolean optimize) {
        this.outer = outer;
        this.name = name;
        this.globals = globals;
        this.optimize = optimize;
        // Place 0 belongs to the function itself.
        locals.add(new Local("", 0));
    }

    // If the last statement is an expression, its value is the result of the
    // program. The interactive mode shows it.
    static Code compile(List<Statement> program, Globals globals, boolean optimize) {

        Compiler compiler = new Compiler(null, "program", globals, optimize);
        List<Statement> statements = program;
        Expression result = new Expression.Literal(null, 1);

        if (!program.isEmpty() && program.getLast() instanceof Statement.Evaluate(var expression, _)) {
            statements = program.subList(0, program.size() - 1);
            result = expression;
        }

        statements.forEach(compiler::compile);
        compiler.compile(result);
        compiler.emit(OpCode.RETURN);
        return compiler.finish(0);
    }

    private Code finish(int parameters) {
        return new Code(name, parameters, Arrays.copyOf(instructions, size), Arrays.copyOf(lines, size),
                constants.toArray(), captures);
    }

    // ----- Writing instructions -----

    private void emit(OpCode code, int... operands) {
        write(code.ordinal());
        for (int operand : operands) {
            write(operand);
        }
    }

    private void write(int value) {
        if (size == instructions.length) {
            instructions = Arrays.copyOf(instructions, 2 * size);
            lines = Arrays.copyOf(lines, 2 * size);
        }
        lines[size] = line;
        instructions[size++] = value;
    }

    private int constant(Object value) {
        return constantNumbers.computeIfAbsent(value, _ -> {
            constants.add(value);
            return constants.size() - 1;
        });
    }

    // The target of a jump forward is not known yet. Returns the position that
    // must be filled in later.
    private int emitJump(OpCode code) {
        emit(code, 0);
        return size - 1;
    }

    private void landHere(int jump) {
        instructions[jump] = size;
    }

    // ----- Variables -----

    private void declareLocal(String variable) {
        for (Local local : locals) {
            if (local.depth == depth && local.name.equals(variable)) {
                throw new LumiException(line, "The variable " + variable + " already exists.");
            }
        }
        locals.add(new Local(variable, depth));
    }

    private int findLocal(String variable) {
        for (int i = locals.size() - 1; i > 0; i--) {
            if (locals.get(i).name.equals(variable)) {
                return i;
            }
        }
        return -1;
    }

    // Looks in the surrounding functions. Every function in between captures
    // the variable too and passes it on.
    private int findCaptured(String variable) {

        if (outer == null) {
            return -1;
        }

        int local = outer.findLocal(variable);
        int index = local >= 0 ? local : outer.findCaptured(variable);

        if (index < 0) {
            return -1;
        }

        Code.Capture capture = new Code.Capture(local >= 0, index);
        int known = captures.indexOf(capture);
        if (known >= 0) {
            return known;
        }
        captures.add(capture);
        return captures.size() - 1;
    }

    private void emitVariable(String variable, OpCode local, OpCode captured, OpCode global) {
        int index = findLocal(variable);
        if (index >= 0) {
            emit(local, index);
            return;
        }
        index = findCaptured(variable);
        if (index >= 0) {
            emit(captured, index);
        } else {
            emit(global, globals.number(variable));
        }
    }

    private boolean isGlobalScope() {
        return outer == null && depth == 0;
    }

    private void beginScope() {
        depth++;
    }

    private void endScope() {
        int count = 0;
        while (locals.getLast().depth == depth) {
            locals.removeLast();
            count++;
        }
        if (count > 0) {
            emit(OpCode.END_SCOPE, count);
        }
        depth--;
    }

    // ----- Statements -----

    private void compile(Statement statement) {

        line = statement.line();

        switch (statement) {
            case Statement.Let(var variable, var value, _) -> {
                compile(value);
                line = statement.line();
                if (isGlobalScope()) {
                    emit(OpCode.DEFINE_GLOBAL, globals.number(variable));
                } else {
                    // The value stays on the stack and is the variable.
                    declareLocal(variable);
                }
            }
            case Statement.Define(var function, _) -> {
                if (isGlobalScope()) {
                    compile(function);
                    emit(OpCode.DEFINE_GLOBAL, globals.number(function.name()));
                } else {
                    declareLocal(function.name());
                    compile(function);
                }
            }
            case Statement.Evaluate(var expression, _) -> {
                compile(expression);
                emit(OpCode.POP);
            }
            case Statement.Block(var statements, _) -> {
                beginScope();
                statements.forEach(this::compile);
                endScope();
            }
            case Statement.If(var condition, var then, var otherwise, _) -> {
                compile(condition);
                int toElse = emitJump(OpCode.JUMP_IF_FALSE);
                compile(then);
                if (otherwise == null) {
                    landHere(toElse);
                } else {
                    int toEnd = emitJump(OpCode.JUMP);
                    landHere(toElse);
                    compile(otherwise);
                    landHere(toEnd);
                }
            }
            case Statement.While(var condition, var body, _) -> {
                Loop loop = new Loop(size, locals.size(), new ArrayList<>());
                compile(condition);
                int toEnd = emitJump(OpCode.JUMP_IF_FALSE);
                loopBody(loop, body);
                landHere(toEnd);
                loop.breaks.forEach(this::landHere);
            }
            case Statement.For loop -> compile(loop);
            case Statement.Break _ -> {
                Loop loop = loops.getFirst();
                leaveScopes(loop);
                loop.breaks.add(emitJump(OpCode.JUMP));
            }
            case Statement.Continue _ -> {
                leaveScopes(loops.getFirst());
                emit(OpCode.JUMP, loops.getFirst().start);
            }
            case Statement.Return(var value, _) -> {
                compile(value);
                emit(OpCode.RETURN);
            }
        }
    }

    // The list and the position are hidden variables. Their names contain a
    // space, so the program cannot use them.
    private void compile(Statement.For statement) {

        beginScope();
        compile(statement.items());
        declareLocal("hidden list");
        emit(OpCode.CONSTANT, constant(0.0));
        declareLocal("hidden position");

        Loop loop = new Loop(size, locals.size(), new ArrayList<>());
        line = statement.line();
        emit(OpCode.NEXT_ITEM, locals.size() - 2, 0);
        int toEnd = size - 1;

        // Every round has its own variable. This is important for functions
        // that are created in the loop.
        beginScope();
        declareLocal(statement.name());
        loops.push(loop);
        compile(statement.body());
        loops.pop();
        endScope();
        emit(OpCode.JUMP, loop.start);

        landHere(toEnd);
        loop.breaks.forEach(this::landHere);
        endScope();
    }

    private void loopBody(Loop loop, Statement body) {
        loops.push(loop);
        compile(body);
        loops.pop();
        emit(OpCode.JUMP, loop.start);
    }

    // break and continue leave blocks in the middle, but the compiler still
    // needs their variables for the following code.
    private void leaveScopes(Loop loop) {
        if (locals.size() > loop.locals) {
            emit(OpCode.END_SCOPE, locals.size() - loop.locals);
        }
    }

    // ----- Expressions -----

    private void compile(Expression expression) {

        line = expression.line();

        switch (expression) {
            case Expression.Literal(var value, _) -> emit(OpCode.CONSTANT, constant(value));
            case Expression.Variable(var variable, _) ->
                    emitVariable(variable, OpCode.GET_LOCAL, OpCode.GET_CAPTURED, OpCode.GET_GLOBAL);
            case Expression.Assign(var variable, var value, _) -> {
                compile(value);
                line = expression.line();
                emitVariable(variable, OpCode.SET_LOCAL, OpCode.SET_CAPTURED, OpCode.SET_GLOBAL);
            }
            case Expression.Negate(var operand, _) -> {
                if (!emitConstant(expression)) {
                    compile(operand);
                    line = expression.line();
                    emit(OpCode.NEGATE);
                }
            }
            case Expression.Not(var operand, _) -> {
                compile(operand);
                emit(OpCode.NOT);
            }
            case Expression.Binary(var operator, var left, var right, _) -> {
                if (!emitConstant(expression)) {
                    compile(left);
                    compile(right);
                    line = expression.line();
                    emit(operator);
                }
            }
            case Expression.Logical(var and, var left, var right, _) -> {
                compile(left);
                int toEnd = emitJump(and ? OpCode.JUMP_OR_POP_IF_FALSE : OpCode.JUMP_OR_POP_IF_TRUE);
                compile(right);
                landHere(toEnd);
            }
            case Expression.Call(var function, var arguments, _) -> {
                compile(function);
                arguments.forEach(this::compile);
                line = expression.line();
                emit(OpCode.CALL, arguments.size());
            }
            case Expression.ListOf(var items, _) -> {
                items.forEach(this::compile);
                emit(OpCode.LIST, items.size());
            }
            case Expression.Index(var target, var index, _) -> {
                compile(target);
                compile(index);
                line = expression.line();
                emit(OpCode.GET_INDEX);
            }
            case Expression.SetIndex(var target, var index, var value, _) -> {
                compile(target);
                compile(index);
                compile(value);
                line = expression.line();
                emit(OpCode.SET_INDEX);
            }
            case Expression.Function function -> {
                Compiler inner = new Compiler(this, function.name(), globals, optimize);
                // The parameters are the first local variables.
                inner.depth = 1;
                function.parameters().forEach(inner::declareLocal);
                function.body().forEach(inner::compile);
                inner.emit(OpCode.CONSTANT, inner.constant(null));
                inner.emit(OpCode.RETURN);
                emit(OpCode.CLOSURE, constant(inner.finish(function.parameters().size())));
            }
        }
    }

    // Constant folding: 60 * 60 * 24 is calculated only once, by the compiler.
    private boolean emitConstant(Expression expression) {
        Double value = optimize ? constantValue(expression) : null;
        if (value != null) {
            emit(OpCode.CONSTANT, constant(value));
        }
        return value != null;
    }

    // Returns null if the value is not known. Errors like 1 / 0 must still
    // happen when the program is running.
    private static Double constantValue(Expression expression) {
        return switch (expression) {
            case Expression.Literal(Double value, _) -> value;
            case Expression.Negate(var operand, _) -> {
                Double value = constantValue(operand);
                yield value == null ? null : (Double) (-value);
            }
            case Expression.Binary(var operator, var left, var right, _) -> {
                Double a = constantValue(left);
                Double b = a == null ? null : constantValue(right);
                if (b == null) {
                    yield null;
                }
                yield switch (operator) {
                    case ADD -> a + b;
                    case SUBTRACT -> a - b;
                    case MULTIPLY -> a * b;
                    case DIVIDE -> b == 0 ? null : (Double) (a / b);
                    case REMAINDER -> b == 0 ? null : (Double) (a % b);
                    default -> null;
                };
            }
            default -> null;
        };
    }
}
