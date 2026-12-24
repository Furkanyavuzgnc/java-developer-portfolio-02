// 110-JsonWriter.java
// Author: Furkan Yavuz Genç
// Description: Turns JSON values back into text.

package json;

import json.Json.JsonArray;
import json.Json.JsonBoolean;
import json.Json.JsonNull;
import json.Json.JsonNumber;
import json.Json.JsonObject;
import json.Json.JsonString;

import java.util.Iterator;
import java.util.Map;

final class JsonWriter {

    private final StringBuilder out = new StringBuilder();
    private final int indent;

    private JsonWriter(int indent) {
        this.indent = indent;
    }

    static String write(Json value, int indent) {
        JsonWriter writer = new JsonWriter(indent);
        writer.append(value, 0);
        return writer.out.toString();
    }

    private void append(Json value, int level) {
        switch (value) {
            case JsonObject(var members) -> appendObject(members, level);
            case JsonArray(var items) -> appendArray(items, level);
            case JsonString(var text) -> appendString(text);
            case JsonNumber(var number) -> out.append(number);
            case JsonBoolean(var bool) -> out.append(bool);
            case JsonNull _ -> out.append("null");
        }
    }

    private void appendObject(Map<String, Json> members, int level) {

        if (members.isEmpty()) {
            out.append("{}");
            return;
        }

        out.append('{');
        Iterator<Map.Entry<String, Json>> iterator = members.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<String, Json> member = iterator.next();
            newLine(level + 1);
            appendString(member.getKey());
            out.append(indent > 0 ? ": " : ":");
            append(member.getValue(), level + 1);
            out.append(iterator.hasNext() ? "," : "");
        }

        newLine(level);
        out.append('}');
    }

    private void appendArray(Iterable<Json> items, int level) {

        Iterator<Json> iterator = items.iterator();

        if (!iterator.hasNext()) {
            out.append("[]");
            return;
        }

        out.append('[');

        while (iterator.hasNext()) {
            newLine(level + 1);
            append(iterator.next(), level + 1);
            out.append(iterator.hasNext() ? "," : "");
        }

        newLine(level);
        out.append(']');
    }

    private void newLine(int level) {
        if (indent > 0) {
            out.append('\n').append(" ".repeat(indent * level));
        }
    }

    private void appendString(String text) {

        out.append('"');

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    // A single half of an emoji cannot be saved as UTF-8.
                    if (c < 0x20 || isLonelySurrogate(text, i)) {
                        out.append("\\u%04x".formatted((int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }

        out.append('"');
    }

    private static boolean isLonelySurrogate(String text, int index) {

        char c = text.charAt(index);

        if (Character.isHighSurrogate(c)) {
            return index + 1 == text.length() || !Character.isLowSurrogate(text.charAt(index + 1));
        }

        return Character.isLowSurrogate(c) && (index == 0 || !Character.isHighSurrogate(text.charAt(index - 1)));
    }
}
