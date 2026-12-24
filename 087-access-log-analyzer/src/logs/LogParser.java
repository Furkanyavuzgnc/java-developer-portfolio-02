// 087-LogParser.java
// Author: Furkan Yavuz Genç
// Description: Reads the "combined" format that is used by the Apache and
// nginx web servers.

package logs;

import java.time.DateTimeException;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LogParser {

    // Named groups make a long expression readable. The part with the referer
    // and the user agent is optional, because the "common" format has none.
    private static final Pattern LINE = Pattern.compile("""
            ^(?<address>\\S+)\\ \\S+\\ \\S+\\                      # client address, identity, user
            \\[(?<time>[^]]+)]\\                                 # [10/Oct/2025:13:55:36 +0200]
            "(?<method>[A-Z]+)\\ (?<path>\\S+)(?:\\ [^"]*)?"\\    # "GET /index.html HTTP/1.1"
            (?<status>\\d{3})\\ (?<bytes>\\d{1,18}|-)            # 200 2326
            (?:\\ "[^"]*"\\ "(?<agent>[^"]*)")?                # "referer" "user agent"
            """, Pattern.COMMENTS);

    // The month names are English on every computer.
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("dd/MMM/yyyy:HH:mm:ss Z", Locale.ENGLISH);

    // An empty result means that the line is damaged.
    public Optional<LogEntry> parse(String line) {

        Matcher matcher = LINE.matcher(line);

        if (!matcher.lookingAt()) {
            return Optional.empty();
        }

        try {
            String agent = matcher.group("agent");
            String bytes = matcher.group("bytes");

            return Optional.of(new LogEntry(
                    matcher.group("address"),
                    OffsetDateTime.parse(matcher.group("time"), TIME),
                    matcher.group("method"),
                    withoutQuery(matcher.group("path")),
                    Integer.parseInt(matcher.group("status")),
                    bytes.equals("-") ? 0 : Long.parseLong(bytes),
                    agent == null ? "" : agent));
        } catch (DateTimeException e) {
            return Optional.empty();
        }
    }

    // /search?q=java and /search?q=sql are the same page.
    private static String withoutQuery(String path) {
        int question = path.indexOf('?');
        return question < 0 ? path : path.substring(0, question);
    }
}
