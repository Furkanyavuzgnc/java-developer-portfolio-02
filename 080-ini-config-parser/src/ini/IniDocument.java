// 080-IniDocument.java
// Author: Furkan Yavuz Genç
// Description: The parsed content: sections with keys and values in their
// original order.

package ini;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class IniDocument {

    // Keys before the first section belong to the section "".
    private final Map<String, Map<String, String>> sections = new LinkedHashMap<>();

    public void put(String section, String key, String value) {
        sections.computeIfAbsent(section, _ -> new LinkedHashMap<>()).put(key, value);
    }

    void addSection(String section) {
        sections.putIfAbsent(section, new LinkedHashMap<>());
    }

    public Set<String> sectionNames() {
        return sections.keySet();
    }

    public Map<String, String> section(String name) {
        return sections.getOrDefault(name, Map.of());
    }

    public Optional<String> get(String section, String key) {
        return Optional.ofNullable(section(section).get(key));
    }

    // Write the document in a form that the parser can read again.
    @Override
    public String toString() {

        StringBuilder text = new StringBuilder();

        sections.forEach((name, values) -> {

            if (!name.isEmpty()) {
                text.append(text.isEmpty() ? "" : "\n").append('[').append(name).append("]\n");
            }

            values.forEach((key, value) -> text.append(key).append(" = ").append(quote(value)).append('\n'));
        });

        return text.toString();
    }

    // Quotes are only needed when the plain value would be read differently.
    private static String quote(String value) {

        boolean plain = value.equals(value.strip()) && !value.isEmpty()
                && value.chars().noneMatch(symbol -> "\"\\;#\n\t$".indexOf(symbol) >= 0);

        return plain ? value : "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\t", "\\t").replace("$", "\\$") + "\"";
    }
}
