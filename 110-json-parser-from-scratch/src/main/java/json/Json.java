// 110-Json.java
// Author: Furkan Yavuz Genç
// Description: A JSON value. The sealed interface lists all kinds, so a
// switch can never forget one.

package json;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public sealed interface Json {

    record JsonObject(Map<String, Json> members) implements Json {

        // Keep the order of the members, although JSON does not require it.
        public JsonObject {
            members = Collections.unmodifiableMap(new LinkedHashMap<>(members));
        }
    }

    record JsonArray(List<Json> items) implements Json {

        public JsonArray {
            items = Collections.unmodifiableList(new ArrayList<>(items));
        }
    }

    record JsonString(String value) implements Json {
    }

    // BigDecimal keeps every digit. A double would change 0.1 or large ids.
    record JsonNumber(BigDecimal value) implements Json {
    }

    record JsonBoolean(boolean value) implements Json {
    }

    enum JsonNull implements Json {
        NULL
    }

    static Json parse(String text) {
        return new JsonParser(text).parse();
    }

    // Compact text without spaces.
    default String toJson() {
        return JsonWriter.write(this, 0);
    }

    // Readable text with the given number of spaces for each level.
    default String toPrettyJson(int indent) {
        return JsonWriter.write(this, indent);
    }

    // Find a value with a path such as "books[0].title".
    default Json at(String path) {
        return JsonPath.find(this, path);
    }
}
