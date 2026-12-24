// 147-Value.java
// Author: Furkan Yavuz Genç
// Description: The types that a key can have.

package store;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public sealed interface Value {

    record Text(String text) implements Value {
    }

    record Items(Deque<String> items) implements Value {
        public Items() {
            this(new ArrayDeque<>());
        }
    }

    record Hash(Map<String, String> fields) implements Value {
        public Hash() {
            this(new LinkedHashMap<>());
        }
    }

    record Members(Set<String> members) implements Value {
        public Members() {
            this(new LinkedHashSet<>());
        }
    }

    default String typeName() {
        return switch (this) {
            case Text _ -> "string";
            case Items _ -> "list";
            case Hash _ -> "hash";
            case Members _ -> "set";
        };
    }

    // Redis has no empty lists: the key disappears with the last item.
    default boolean isEmpty() {
        return switch (this) {
            case Text _ -> false;
            case Items(var items) -> items.isEmpty();
            case Hash(var fields) -> fields.isEmpty();
            case Members(var members) -> members.isEmpty();
        };
    }
}
