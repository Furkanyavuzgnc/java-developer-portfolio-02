// 149-Values.java
// Author: Furkan Yavuz Genç
// Description: Rules for the values of Lumi: numbers, texts, true, false,
// nil, lists and functions.

package lumi;

import java.util.ArrayList;
import java.util.List;

final class Values {

    private static final int MAX_TEXT = 100_000_000;

    private Values() {
    }

    // Only false and nil count as false.
    static boolean isTrue(Object value) {
        return value != null && !Boolean.FALSE.equals(value);
    }

    // Lists are equal if they are the same object.
    static boolean areEqual(Object a, Object b) {
        if (a instanceof Double x && b instanceof Double y) {
            return x.doubleValue() == y.doubleValue();
        }
        return a == b || a instanceof String && a.equals(b) || a instanceof Boolean && a.equals(b);
    }

    static String typeName(Object value) {
        return switch (value) {
            case null -> "nil";
            case Double _ -> "number";
            case String _ -> "text";
            case Boolean _ -> "boolean";
            case List<?> _ -> "list";
            default -> "function";
        };
    }

    static String toText(Object value) {
        if (value instanceof String text) {
            return text;
        }
        StringBuilder text = new StringBuilder();
        append(text, value, new ArrayList<>());
        return text.toString();
    }

    // outer: the lists that are being printed. A list can contain itself.
    private static void append(StringBuilder text, Object value, List<Object> outer) {
        if (text.length() > MAX_TEXT) {
            throw new IllegalArgumentException("The text is too long.");
        }
        switch (value) {
            case null -> text.append("nil");
            case Double number -> {
                if (number == Math.rint(number) && Math.abs(number) < 1e15) {
                    text.append((long) (double) number);
                } else {
                    text.append(number);
                }
            }
            case String string -> text.append('"').append(string).append('"');
            case List<?> list -> {
                if (outer.stream().anyMatch(other -> other == list) || outer.size() == 100) {
                    text.append("[...]");
                    return;
                }
                outer.add(list);
                text.append('[');
                for (int i = 0; i < list.size(); i++) {
                    text.append(i > 0 ? ", " : "");
                    append(text, list.get(i), outer);
                }
                text.append(']');
                outer.removeLast();
            }
            case Closure(var code, _) -> text.append("<fn ").append(code.name()).append('>');
            case NativeFunction function -> text.append("<fn ").append(function.name()).append('>');
            default -> text.append(value);
        }
    }
}
