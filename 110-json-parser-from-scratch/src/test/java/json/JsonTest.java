// 110-JsonTest.java
// Author: Furkan Yavuz Genç
// Description: Tests valid and invalid texts, writing and paths.

package json;

import json.Json.JsonArray;
import json.Json.JsonBoolean;
import json.Json.JsonNull;
import json.Json.JsonNumber;
import json.Json.JsonObject;
import json.Json.JsonString;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonTest {

    @Test
    void readsAllKindsOfValues() {

        Json value = Json.parse(" {\"a\": [1, -2.50, 3e2], \"b\": true, \"c\": null, \"d\": \"x\", \"e\": {}} ");

        assertEquals(new JsonObject(Map.of(
                "a", new JsonArray(List.of(new JsonNumber(new BigDecimal("1")),
                        new JsonNumber(new BigDecimal("-2.50")), new JsonNumber(new BigDecimal("3E+2")))),
                "b", new JsonBoolean(true),
                "c", JsonNull.NULL,
                "d", new JsonString("x"),
                "e", new JsonObject(Map.of()))), value);
    }

    @Test
    void readsEscapeSequences() {
        assertEquals(new JsonString("\"\\/\b\f\n\r\t\u00fc\ud83d\ude00"),
                Json.parse("\"\\\"\\\\\\/\\b\\f\\n\\r\\t\\u00fC\\uD83d\\ude00\""));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "{", "[", "[1", "[1,", "[1,]", "[,1]", "{\"a\"}", "{\"a\":}", "{\"a\":1,}",
            "{a:1}", "{'a':1}", "{\"a\" 1}", "[1 2]", "1 2", "]", "tru", "True", "nulll", "NaN", "Infinity",
            "01", "-", "-01", "+1", ".5", "1.", "1.e5", "1e", "1e+", "0x10", "1_000",
            "\"", "\"abc", "\"\\x\"", "\"\\u12\"", "\"\\u12g4\"", "\"\\", "\"a\nb\"", "\"a\tb\"",
            "// comment\n1", "[1]\u00a0", "1e999999999", "{\"a\":1,\"a\":2}", "\ufeff1"})
    void rejectsInvalidTexts(String text) {
        assertThrows(JsonException.class, () -> Json.parse(text));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"{\"a\": 1,}|1|9", "[1 2]|1|4", "[true, flase]|1|8"})
    void reportsThePosition(String text, int line, int column) {
        JsonException error = assertThrows(JsonException.class, () -> Json.parse(text));
        assertEquals(line, error.line());
        assertEquals(column, error.column());
    }

    @Test
    void countsLines() {
        JsonException error = assertThrows(JsonException.class, () -> Json.parse("{\n  \"a\": 1\n  \"b\": 2\n}"));
        assertEquals(3, error.line());
        assertEquals(3, error.column());
    }

    @Test
    void deepNestingIsRejectedWithoutStackOverflow() {
        Json.parse("[".repeat(400) + "]".repeat(400));
        assertThrows(JsonException.class, () -> Json.parse("[".repeat(100_000)));
    }

    @Test
    void numbersKeepAllDigits() {
        String text = "123456789012345678901234567890.12345678901234567890";
        assertEquals(text, Json.parse(text).toJson());
    }

    @Test
    void prettyTextHasOneMemberPerLine() {
        assertEquals("""
                {
                  "a": [
                    1,
                    []
                  ],
                  "b": {}
                }""", Json.parse("{\"a\":[1,[]],\"b\":{}}").toPrettyJson(2));
    }

    @Test
    void pathsFindValues() {

        Json value = Json.parse("{\"books\": [{\"title\": \"A\"}, {\"title\": \"B\"}]}");

        assertEquals(new JsonString("B"), value.at("books[1].title"));
        assertEquals(value, value.at(""));
        assertThrows(NoSuchElementException.class, () -> value.at("books[2]"));
        assertThrows(NoSuchElementException.class, () -> value.at("books.title"));
        assertThrows(IllegalArgumentException.class, () -> value.at("books[x]"));
    }

    // Create random values, write them and read them again.
    @Test
    void randomValuesSurviveARoundTrip() {

        Random random = new Random(110);

        for (int i = 0; i < 5000; i++) {
            Json value = randomValue(random, 0);
            assertEquals(value, Json.parse(value.toJson()));
            assertEquals(value, Json.parse(value.toPrettyJson(1 + random.nextInt(4))));
        }
    }

    // Damaged texts may only cause a JsonException and nothing else.
    @Test
    void damagedTextsNeverCrash() {

        Random random = new Random(7);
        int rejected = 0;

        for (int i = 0; i < 20_000; i++) {

            StringBuilder text = new StringBuilder(randomValue(random, 0).toJson());
            int position = random.nextInt(text.length());

            if (random.nextBoolean()) {
                text.deleteCharAt(position);
            } else {
                text.insert(position, "{}[]\",:\\u01e.-tn".charAt(random.nextInt(16)));
            }

            try {
                Json.parse(text.toString());
            } catch (JsonException e) {
                rejected++;
            }
        }

        assertTrue(rejected > 5000);
    }

    private static Json randomValue(Random random, int depth) {
        return switch (random.nextInt(depth > 4 ? 4 : 6)) {
            case 0 -> new JsonString(randomText(random));
            case 1 -> new JsonNumber(BigDecimal.valueOf(random.nextInt(), random.nextInt(40) - 20));
            case 2 -> new JsonBoolean(random.nextBoolean());
            case 3 -> JsonNull.NULL;
            case 4 -> {
                List<Json> items = new ArrayList<>();
                for (int i = random.nextInt(5); i > 0; i--) {
                    items.add(randomValue(random, depth + 1));
                }
                yield new JsonArray(items);
            }
            default -> {
                Map<String, Json> members = new LinkedHashMap<>();
                for (int i = random.nextInt(5); i > 0; i--) {
                    members.put(randomText(random), randomValue(random, depth + 1));
                }
                yield new JsonObject(members);
            }
        };
    }

    // Also control characters and single halves of emojis.
    private static String randomText(Random random) {
        StringBuilder text = new StringBuilder();
        for (int i = random.nextInt(8); i > 0; i--) {
            text.append((char) (random.nextBoolean() ? random.nextInt(128) : random.nextInt(65536)));
        }
        return text.toString();
    }
}
