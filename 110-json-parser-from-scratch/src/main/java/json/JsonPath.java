// 110-JsonPath.java
// Author: Furkan Yavuz Genç
// Description: Finds values with simple paths such as "books[0].title".

package json;

import json.Json.JsonArray;
import json.Json.JsonObject;

import java.util.NoSuchElementException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class JsonPath {

    // Either a name, optionally with a dot in front, or an index.
    private static final Pattern STEP = Pattern.compile("\\.?([^.\\[\\]]+)|\\[(\\d{1,9})]");

    private JsonPath() {
    }

    static Json find(Json root, String path) {

        Json current = root;
        Matcher matcher = STEP.matcher(path);
        int end = 0;

        while (end < path.length()) {

            if (!matcher.find(end) || matcher.start() != end) {
                throw new IllegalArgumentException("Invalid path at position " + (end + 1) + ": " + path);
            }

            Json next = null;

            if (matcher.group(1) != null && current instanceof JsonObject(var members)) {
                next = members.get(matcher.group(1));
            } else if (matcher.group(2) != null && current instanceof JsonArray(var items)) {
                int index = Integer.parseInt(matcher.group(2));
                next = index < items.size() ? items.get(index) : null;
            }
            if (next == null) {
                throw new NoSuchElementException("Nothing was found at: " + path.substring(0, matcher.end()));
            }

            current = next;
            end = matcher.end();
        }

        return current;
    }
}
