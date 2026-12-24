// 110-JsonParser.java
// Author: Furkan Yavuz Genç
// Description: A recursive descent parser for the complete JSON standard
// (RFC 8259).

package json;

import json.Json.JsonArray;
import json.Json.JsonBoolean;
import json.Json.JsonNull;
import json.Json.JsonNumber;
import json.Json.JsonObject;
import json.Json.JsonString;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class JsonParser {

    // Without a limit, a text with 100,000 opening brackets would cause a
    // StackOverflowError.
    private static final int MAX_DEPTH = 500;

    // A tiny text such as 1e999999999 could otherwise create a gigantic number.
    private static final int MAX_EXPONENT = 10_000;

    private final String text;
    private int position;

    JsonParser(String text) {
        this.text = text;
    }

    Json parse() {

        Json value = parseValue(0);
        skipSpaces();

        if (position < text.length()) {
            throw error("Unexpected text after the end of the value");
        }

        return value;
    }

    // The first character already decides which kind of value follows.
    private Json parseValue(int depth) {

        if (depth > MAX_DEPTH) {
            throw error("The nesting is too deep");
        }

        skipSpaces();

        return switch (peek()) {
            case '{' -> parseObject(depth);
            case '[' -> parseArray(depth);
            case '"' -> new JsonString(parseString());
            case 't' -> parseWord("true", new JsonBoolean(true));
            case 'f' -> parseWord("false", new JsonBoolean(false));
            case 'n' -> parseWord("null", JsonNull.NULL);
            case '-', '0', '1', '2', '3', '4', '5', '6', '7', '8', '9' -> parseNumber();
            case 0 -> throw error("The text ends too early");
            default -> throw error("Unexpected character '" + peek() + "'");
        };
    }

    private JsonObject parseObject(int depth) {

        Map<String, Json> members = new LinkedHashMap<>();
        position++;
        skipSpaces();

        if (accept('}')) {
            return new JsonObject(members);
        }

        do {
            skipSpaces();

            if (peek() != '"') {
                throw error("Expected a name in double quotes");
            }

            int start = position;
            String name = parseString();

            // The standard allows double names, but they are almost always a
            // mistake and every program treats them differently.
            if (members.containsKey(name)) {
                position = start;
                throw error("The name \"" + name + "\" is used twice");
            }

            skipSpaces();
            expect(':');
            members.put(name, parseValue(depth + 1));
            skipSpaces();
        } while (accept(','));

        expect('}');
        return new JsonObject(members);
    }

    private JsonArray parseArray(int depth) {

        List<Json> items = new ArrayList<>();
        position++;
        skipSpaces();

        if (accept(']')) {
            return new JsonArray(items);
        }

        do {
            items.add(parseValue(depth + 1));
            skipSpaces();
        } while (accept(','));

        expect(']');
        return new JsonArray(items);
    }

    private String parseString() {

        StringBuilder result = new StringBuilder();
        position++;

        while (true) {

            if (position >= text.length()) {
                throw error("The string is not closed");
            }

            char c = text.charAt(position);

            if (c == '"') {
                position++;
                return result.toString();
            }
            if (c < 0x20) {
                throw error("Line breaks and control characters must be escaped in a string");
            }
            if (c == '\\') {
                position++;
                result.append(parseEscape());
            } else {
                result.append(c);
                position++;
            }
        }
    }

    private char parseEscape() {

        char c = peek();

        char result = switch (c) {
            case '"', '\\', '/' -> c;
            case 'b' -> '\b';
            case 'f' -> '\f';
            case 'n' -> '\n';
            case 'r' -> '\r';
            case 't' -> '\t';
            case 'u' -> parseUnicode();
            default -> throw error("Invalid escape sequence");
        };

        position++;
        return result;
    }

    // Four hexadecimal digits. Characters such as emojis consist of two of
    // these sequences, exactly like in a Java string.
    private char parseUnicode() {

        int code = 0;

        for (int i = 0; i < 4; i++) {
            position++;
            char c = peek();
            int digit = c < 128 ? Character.digit(c, 16) : -1;
            if (digit < 0) {
                throw error("Expected four hexadecimal digits");
            }
            code = code * 16 + digit;
        }

        return (char) code;
    }

    private JsonNumber parseNumber() {

        int start = position;
        accept('-');

        // Numbers such as 007 are not allowed.
        if (!accept('0')) {
            readDigits();
        }
        if (accept('.')) {
            readDigits();
        }
        if (accept('e') || accept('E')) {

            if (!accept('+')) {
                accept('-');
            }

            int exponentStart = position;
            readDigits();
            checkExponent(text.substring(exponentStart, position));
        }

        return new JsonNumber(new BigDecimal(text.substring(start, position)));
    }

    private void checkExponent(String digits) {
        String shortened = digits.replaceFirst("^0+", "");
        if (shortened.length() > 5 || !shortened.isEmpty() && Integer.parseInt(shortened) > MAX_EXPONENT) {
            throw error("The exponent is too large");
        }
    }

    private void readDigits() {

        int start = position;

        while (peek() >= '0' && peek() <= '9') {
            position++;
        }
        if (position == start) {
            throw error("Expected a digit");
        }
    }

    private Json parseWord(String word, Json value) {

        if (!text.startsWith(word, position)) {
            throw error("Expected " + word);
        }

        position += word.length();
        return value;
    }

    private void skipSpaces() {
        while (position < text.length() && " \t\r\n".indexOf(text.charAt(position)) >= 0) {
            position++;
        }
    }

    // Returns 0 at the end of the text.
    private char peek() {
        return position < text.length() ? text.charAt(position) : 0;
    }

    private boolean accept(char expected) {
        if (position < text.length() && text.charAt(position) == expected) {
            position++;
            return true;
        }
        return false;
    }

    private void expect(char expected) {
        if (!accept(expected)) {
            throw error("Expected '" + expected + "'");
        }
    }

    // Line and column are only calculated when they are really needed.
    private JsonException error(String message) {

        int end = Math.min(position, text.length());
        int line = 1;
        int lineStart = 0;

        for (int i = 0; i < end; i++) {
            if (text.charAt(i) == '\n') {
                line++;
                lineStart = i + 1;
            }
        }

        return new JsonException(message, line, end - lineStart + 1);
    }
}
