// 147-Reply.java
// Author: Furkan Yavuz Genç
// Description: An answer in the format RESP (REdis Serialization Protocol).

package resp;

import java.util.ArrayList;
import java.util.List;

/*
 * All texts in this project contain one byte per char (ISO 8859-1). So a value
 * can be anything, also an image, and arrives exactly as it was sent. Java
 * stores such strings with one byte per char.
 */
public sealed interface Reply {

    // +OK
    record Simple(String text) implements Reply {
    }

    // -ERR something is wrong
    record Error(String text) implements Reply {
    }

    // :42
    record Int(long value) implements Reply {
    }

    // $5 and then "hello", or $-1 for null
    record Bulk(String value) implements Reply {
    }

    // *2 and then two replies, or *-1 for null
    record Array(List<? extends Reply> items) implements Reply {
    }

    Reply OK = new Simple("OK");
    Reply NULL = new Bulk(null);

    static Reply of(boolean value) {
        return new Int(value ? 1 : 0);
    }

    static Reply of(Iterable<String> values) {
        List<Reply> items = new ArrayList<>();
        values.forEach(value -> items.add(new Bulk(value)));
        return new Array(items);
    }

    // The same format is used for commands of a client.
    static void append(StringBuilder target, Reply reply) {
        switch (reply) {
            case Simple(var text) -> target.append('+').append(text).append("\r\n");
            case Error(var text) -> target.append('-').append(text).append("\r\n");
            case Int(var value) -> target.append(':').append(value).append("\r\n");
            case Bulk(var value) -> {
                if (value == null) {
                    target.append("$-1\r\n");
                } else {
                    target.append('$').append(value.length()).append("\r\n").append(value).append("\r\n");
                }
            }
            case Array(var items) -> {
                if (items == null) {
                    target.append("*-1\r\n");
                } else {
                    target.append('*').append(items.size()).append("\r\n");
                    items.forEach(item -> append(target, item));
                }
            }
        }
    }
}
