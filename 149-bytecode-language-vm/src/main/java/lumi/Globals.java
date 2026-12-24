// 149-Globals.java
// Author: Furkan Yavuz Genç
// Description: The global variables. The compiler replaces their names by
// numbers.

package lumi;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class Globals {

    // Known by name, but not defined yet
    private static final Object UNDEFINED = new Object();

    private final Map<String, Integer> numbers = new HashMap<>();
    private final List<String> names = new ArrayList<>();
    private final List<Object> values = new ArrayList<>();

    int number(String name) {
        return numbers.computeIfAbsent(name, _ -> {
            names.add(name);
            values.add(UNDEFINED);
            return names.size() - 1;
        });
    }

    String name(int number) {
        return names.get(number);
    }

    void define(int number, Object value) {
        values.set(number, value);
    }

    boolean isDefined(int number) {
        return values.get(number) != UNDEFINED;
    }

    Object get(int number) {
        return values.get(number);
    }
}
