// 080-IniParser.java
// Author: Furkan Yavuz Genç
// Description: Reads INI text with sections, comments, quoted values,
// escapes and references to other values.

package ini;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public class IniParser {

    private static final Pattern KEY = Pattern.compile("[\\p{L}\\p{N}_.-]+");

    // Provides values for ${NAME} when they are not in the file.
    private final Map<String, String> environment;

    public IniParser(Map<String, String> environment) {
        this.environment = environment;
    }

    public IniDocument parse(List<String> lines) {

        IniDocument document = new IniDocument();
        String section = "";

        for (int i = 0; i < lines.size(); i++) {

            int number = i + 1;
            String line = lines.get(i).strip();

            // Some Windows editors write an invisible mark at the beginning.
            if (i == 0 && line.startsWith("\uFEFF")) {
                line = line.substring(1);
            }

            if (line.isEmpty() || line.startsWith(";") || line.startsWith("#")) {
                continue;
            }

            if (line.startsWith("[")) {
                section = parseSection(line, number, document);
                continue;
            }

            int equals = line.indexOf('=');

            if (equals < 0) {
                throw new IniException(number, "'=' is missing.");
            }

            String key = line.substring(0, equals).strip();

            if (!KEY.matcher(key).matches()) {
                throw new IniException(number, "'" + key + "' is not a valid key.");
            }
            if (document.get(section, key).isPresent()) {
                throw new IniException(number, "The key '" + key + "' appears twice in this section.");
            }

            document.put(section, key, parseValue(line.substring(equals + 1).strip(), section, number, document));
        }

        return document;
    }

    private String parseSection(String line, int number, IniDocument document) {

        if (!line.endsWith("]") || line.length() < 3) {
            throw new IniException(number, "A section must look like [name].");
        }

        String name = line.substring(1, line.length() - 1).strip();
        document.addSection(name);
        return name;
    }

    // Read the value symbol by symbol, because quotes change the meaning of
    // spaces and comment signs.
    private String parseValue(String text, String section, int number, IniDocument document) {

        boolean quoted = text.startsWith("\"");
        StringBuilder value = new StringBuilder();
        int i = quoted ? 1 : 0;

        while (i < text.length()) {

            char symbol = text.charAt(i);

            if (quoted && symbol == '"') {
                checkRest(text.substring(i + 1).strip(), number);
                return value.toString();
            }

            // In plain values a comment sign after a space ends the value.
            if (!quoted && (symbol == ';' || symbol == '#') && (i == 0 || Character.isWhitespace(text.charAt(i - 1)))) {
                break;
            }

            if (quoted && symbol == '\\') {
                if (i + 1 == text.length()) {
                    break;
                }
                value.append(unescape(text.charAt(i + 1), number));
                i += 2;
            } else if (symbol == '$' && text.startsWith("${", i)) {
                int end = text.indexOf('}', i);
                if (end < 0) {
                    throw new IniException(number, "'}' is missing.");
                }
                value.append(resolve(text.substring(i + 2, end), section, number, document));
                i = end + 1;
            } else {
                value.append(symbol);
                i++;
            }
        }

        if (quoted) {
            throw new IniException(number, "The closing quote is missing.");
        }

        return value.toString().strip();
    }

    private static void checkRest(String rest, int number) {
        if (!rest.isEmpty() && !rest.startsWith(";") && !rest.startsWith("#")) {
            throw new IniException(number, "Unexpected text after the closing quote.");
        }
    }

    private static char unescape(char symbol, int number) {

        return switch (symbol) {
            case 'n' -> '\n';
            case 't' -> '\t';
            case '"', '\\', '$' -> symbol;
            default -> throw new IniException(number, "Unknown escape '\\" + symbol + "'.");
        };
    }

    // ${key} reads the same section, ${section:key} another one and ${NAME:-text}
    // uses the text when nothing was found. Only earlier lines can be used,
    // so references can never form a circle.
    private String resolve(String reference, String section, int number, IniDocument document) {

        int fallbackStart = reference.indexOf(":-");
        String name = fallbackStart < 0 ? reference : reference.substring(0, fallbackStart);
        int colon = name.indexOf(':');

        String value = colon >= 0
                ? document.get(name.substring(0, colon), name.substring(colon + 1)).orElse(null)
                : document.get(section, name)
                .or(() -> document.get("", name))
                .orElse(environment.get(name));

        if (value != null) {
            return value;
        }
        if (fallbackStart >= 0) {
            return reference.substring(fallbackStart + 2);
        }

        throw new IniException(number, "'${" + reference + "}' is not defined before this line.");
    }
}
