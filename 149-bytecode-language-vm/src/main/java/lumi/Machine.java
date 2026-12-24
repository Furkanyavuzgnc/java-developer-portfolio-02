// 149-Machine.java
// Author: Furkan Yavuz Genç
// Description: The virtual machine. It executes the bytecode with its own
// stack.

package lumi;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class Machine {

    // Functions in Lumi do not use the stack of Java. Therefore, a deep
    // recursion is possible, and an endless one gives a clear message.
    private static final int MAX_CALLS = 100_000;

    private static final int TRACE_LINES = 8;

    // A running function. base: its first position on the stack
    private static final class Frame {
        private Closure closure;
        private int position;
        private int base;
    }

    private final Globals globals;
    private Object[] stack = new Object[1024];
    private int top;
    private Frame[] frames = new Frame[64];
    private int frameCount;

    // All captured variables that are still on the stack, from top to bottom
    private Closure.Captured open;

    Machine(Globals globals) {
        this.globals = globals;
    }

    Object run(Code program) {
        top = 0;
        frameCount = 0;
        open = null;
        Closure closure = new Closure(program, new Closure.Captured[0]);
        push(closure);
        enter(closure, 0);
        try {
            return execute();
        } catch (IllegalArgumentException e) {
            throw error(e.getMessage());
        } catch (OutOfMemoryError e) {
            stack = new Object[1024];
            throw new LumiException("The program needs too much memory.", "");
        }
    }

    private void push(Object value) {
        if (top == stack.length) {
            stack = Arrays.copyOf(stack, 2 * top);
        }
        stack[top++] = value;
    }

    private Object pop() {
        Object value = stack[--top];
        stack[top] = null;
        return value;
    }

    private Object execute() {

        Frame frame = frames[frameCount - 1];
        int[] code = frame.closure.code().instructions();
        Object[] constants = frame.closure.code().constants();
        int position = frame.position;

        while (true) {

            // For error messages: the machine always knows where it is.
            frame.position = position;

            switch (OpCode.of(code[position++])) {

                case CONSTANT -> push(constants[code[position++]]);
                case POP -> pop();

                case GET_LOCAL -> push(stack[frame.base + code[position++]]);
                // An assignment is an expression, so the value stays.
                case SET_LOCAL -> stack[frame.base + code[position++]] = stack[top - 1];
                case GET_GLOBAL -> {
                    int number = code[position++];
                    requireDefined(number);
                    push(globals.get(number));
                }
                case SET_GLOBAL -> {
                    int number = code[position++];
                    requireDefined(number);
                    globals.define(number, stack[top - 1]);
                }
                case DEFINE_GLOBAL -> globals.define(code[position++], pop());
                case GET_CAPTURED -> {
                    Closure.Captured captured = frame.closure.captured()[code[position++]];
                    push(captured.position >= 0 ? stack[captured.position] : captured.value);
                }
                case SET_CAPTURED -> {
                    Closure.Captured captured = frame.closure.captured()[code[position++]];
                    if (captured.position >= 0) {
                        stack[captured.position] = stack[top - 1];
                    } else {
                        captured.value = stack[top - 1];
                    }
                }
                case END_SCOPE -> removeDownTo(top - code[position++]);

                case ADD -> {
                    Object b = pop();
                    Object a = pop();
                    if (a instanceof Double x && b instanceof Double y) {
                        push(x + y);
                    } else if (a instanceof String || b instanceof String) {
                        push(connect(Values.toText(a), Values.toText(b)));
                    } else {
                        throw new IllegalArgumentException("Cannot add " + Values.typeName(a) + " and "
                                + Values.typeName(b) + ".");
                    }
                }
                case SUBTRACT -> {
                    double b = number(pop());
                    push(number(pop()) - b);
                }
                case MULTIPLY -> {
                    double b = number(pop());
                    push(number(pop()) * b);
                }
                case DIVIDE -> {
                    double b = divisor(pop());
                    push(number(pop()) / b);
                }
                case REMAINDER -> {
                    double b = divisor(pop());
                    push(number(pop()) % b);
                }
                case NEGATE -> push(-number(pop()));
                case NOT -> push(!Values.isTrue(pop()));
                case EQUAL -> push(Values.areEqual(pop(), pop()));
                case NOT_EQUAL -> push(!Values.areEqual(pop(), pop()));
                case LESS -> {
                    double b = number(pop());
                    push(number(pop()) < b);
                }
                case LESS_EQUAL -> {
                    double b = number(pop());
                    push(number(pop()) <= b);
                }
                case GREATER -> {
                    double b = number(pop());
                    push(number(pop()) > b);
                }
                case GREATER_EQUAL -> {
                    double b = number(pop());
                    push(number(pop()) >= b);
                }

                case JUMP -> position = code[position];
                case JUMP_IF_FALSE -> position = Values.isTrue(pop()) ? position + 1 : code[position];
                case JUMP_OR_POP_IF_FALSE -> {
                    if (Values.isTrue(stack[top - 1])) {
                        pop();
                        position++;
                    } else {
                        position = code[position];
                    }
                }
                case JUMP_OR_POP_IF_TRUE -> {
                    if (Values.isTrue(stack[top - 1])) {
                        position = code[position];
                    } else {
                        pop();
                        position++;
                    }
                }
                case NEXT_ITEM -> {
                    int place = frame.base + code[position];
                    int index = (int) (double) (Double) stack[place + 1];
                    Object items = stack[place];
                    if (!(items instanceof List<?> || items instanceof String)) {
                        throw new IllegalArgumentException("for needs a list or a text, not " + Values.typeName(items)
                                + ".");
                    }
                    if (index < length(items)) {
                        stack[place + 1] = index + 1.0;
                        push(item(items, index));
                        position += 2;
                    } else {
                        position = code[position + 1];
                    }
                }

                case CLOSURE -> {
                    Code inner = (Code) constants[code[position++]];
                    Closure.Captured[] captured = new Closure.Captured[inner.captures().size()];
                    for (int i = 0; i < captured.length; i++) {
                        Code.Capture capture = inner.captures().get(i);
                        captured[i] = capture.local() ? capture(frame.base + capture.index())
                                : frame.closure.captured()[capture.index()];
                    }
                    push(new Closure(inner, captured));
                }
                case CALL -> {
                    int arguments = code[position++];
                    Object function = stack[top - 1 - arguments];
                    if (function instanceof Closure closure) {
                        frame.position = position;
                        enter(closure, arguments);
                        frame = frames[frameCount - 1];
                        code = closure.code().instructions();
                        constants = closure.code().constants();
                        position = 0;
                    } else if (function instanceof NativeFunction(var name, var parameters, var body)) {
                        checkArguments(name, parameters, arguments);
                        Object result = body.call(Arrays.asList(Arrays.copyOfRange(stack, top - arguments, top)));
                        removeDownTo(top - arguments - 1);
                        push(result);
                    } else {
                        throw new IllegalArgumentException("A " + Values.typeName(function) + " cannot be called.");
                    }
                }
                case RETURN -> {
                    Object result = pop();
                    removeDownTo(frame.base);
                    frameCount--;
                    if (frameCount == 0) {
                        return result;
                    }
                    push(result);
                    frame = frames[frameCount - 1];
                    code = frame.closure.code().instructions();
                    constants = frame.closure.code().constants();
                    position = frame.position;
                }

                case LIST -> {
                    int count = code[position++];
                    List<Object> list = new ArrayList<>(Arrays.asList(stack).subList(top - count, top));
                    removeDownTo(top - count);
                    push(list);
                }
                case GET_INDEX -> {
                    Object index = pop();
                    Object target = pop();
                    push(item(target, index(target, index)));
                }
                case SET_INDEX -> {
                    Object value = pop();
                    Object index = pop();
                    Object target = pop();
                    if (target instanceof String) {
                        throw new IllegalArgumentException("A text cannot be changed.");
                    }
                    list(target).set(index(target, index), value);
                    push(value);
                }
            }
        }
    }

    // ----- Calls and variables -----

    private void enter(Closure closure, int arguments) {

        checkArguments(closure.code().name(), closure.code().parameters(), arguments);

        if (frameCount == MAX_CALLS) {
            throw new IllegalArgumentException("Too many nested calls.");
        }
        if (frameCount == frames.length) {
            frames = Arrays.copyOf(frames, 2 * frameCount);
        }
        if (frames[frameCount] == null) {
            frames[frameCount] = new Frame();
        }

        Frame frame = frames[frameCount++];
        frame.closure = closure;
        frame.position = 0;
        frame.base = top - arguments - 1;
    }

    private static void checkArguments(String name, int expected, int actual) {
        if (expected >= 0 && expected != actual) {
            throw new IllegalArgumentException(name + " needs " + expected + " arguments, but got " + actual + ".");
        }
    }

    // Two functions that use the same variable must share one object.
    private Closure.Captured capture(int position) {

        Closure.Captured previous = null;
        Closure.Captured current = open;

        while (current != null && current.position > position) {
            previous = current;
            current = current.next;
        }
        if (current != null && current.position == position) {
            return current;
        }

        Closure.Captured created = new Closure.Captured(position, current);
        if (previous == null) {
            open = created;
        } else {
            previous.next = created;
        }
        return created;
    }

    private void removeDownTo(int position) {
        while (open != null && open.position >= position) {
            Closure.Captured captured = open;
            captured.value = stack[captured.position];
            captured.position = -1;
            open = captured.next;
            captured.next = null;
        }
        while (top > position) {
            stack[--top] = null;
        }
    }

    private void requireDefined(int number) {
        if (!globals.isDefined(number)) {
            throw new IllegalArgumentException("The variable " + globals.name(number) + " does not exist.");
        }
    }

    // ----- Values -----

    private static String connect(String a, String b) {
        if ((long) a.length() + b.length() > 100_000_000) {
            throw new IllegalArgumentException("The text is too long.");
        }
        return a + b;
    }

    private static double number(Object value) {
        if (value instanceof Double number) {
            return number;
        }
        throw new IllegalArgumentException("Expected a number, but got " + Values.typeName(value) + ".");
    }

    private static double divisor(Object value) {
        double number = number(value);
        if (number == 0) {
            throw new IllegalArgumentException("Division by zero.");
        }
        return number;
    }

    // Lumi creates only lists of objects.
    @SuppressWarnings("unchecked")
    static List<Object> list(Object value) {
        if (value instanceof List<?> list) {
            return (List<Object>) list;
        }
        throw new IllegalArgumentException("Expected a list, but got " + Values.typeName(value) + ".");
    }

    static int length(Object value) {
        return value instanceof String text ? text.length() : list(value).size();
    }

    private static Object item(Object target, int index) {
        return target instanceof String text ? String.valueOf(text.charAt(index)) : list(target).get(index);
    }

    private static int index(Object target, Object index) {
        double number = number(index);
        int length = length(target);
        if (number != Math.rint(number) || number < 0 || number >= length) {
            throw new IllegalArgumentException("The position " + Values.toText(index)
                    + " does not exist. The length is " + length + ".");
        }
        return (int) number;
    }

    // ----- Errors -----

    private LumiException error(String message) {

        StringBuilder trace = new StringBuilder();

        for (int i = frameCount - 1; i >= 0; i--) {
            if (frameCount - i > TRACE_LINES && i > 0) {
                trace.append("\n  ... ").append(i).append(" more calls");
                i = 0;
            }
            Frame frame = frames[i];
            // Waiting functions already point behind the call.
            int position = i == frameCount - 1 ? frame.position : frame.position - 1;
            trace.append("\n  in ").append(frame.closure.code().name()).append(", line ")
                    .append(frame.closure.code().lines()[position]);
        }

        return new LumiException(message, trace.toString());
    }
}
