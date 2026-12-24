// 087-ExampleLog.java
// Author: Furkan Yavuz Genç
// Description: Writes a realistic log file with normal visitors, a search
// engine and a password attack.

package logs;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Random;

public final class ExampleLog {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("dd/MMM/yyyy:HH:mm:ss Z", Locale.ENGLISH);

    private static final String[] PATHS = {"/", "/", "/", "/products", "/products", "/products/42",
            "/cart", "/search?q=java", "/about", "/style.css", "/old-page", "/favicon.ico"};

    private ExampleLog() {
    }

    public static void write(Path file, int lines, long seed) throws IOException {

        Random random = new Random(seed);
        OffsetDateTime start = OffsetDateTime.of(2025, 10, 6, 0, 0, 0, 0, ZoneOffset.ofHours(2));

        try (BufferedWriter writer = Files.newBufferedWriter(file)) {
            for (int i = 0; i < lines; i++) {

                // The day starts slowly and most visitors come in the evening.
                double part = Math.sqrt((double) i / lines);
                OffsetDateTime time = start.plusSeconds((long) (part * 86_399));

                writer.write(createLine(random, time, part));
                writer.newLine();
            }
        }
    }

    // All addresses belong to ranges that are reserved for documentation.
    private static String createLine(Random random, OffsetDateTime time, double part) {

        if (random.nextInt(2_000) == 0) {
            return "a damaged line \u0000 without any structure";
        }

        if (part > 0.60 && part < 0.61) {
            return format("203.0.113.66", time, "POST", "/login", 401, 512, "script/1.0");
        }

        if (random.nextInt(12) == 0) {
            return format("192.0.2.10", time, "GET", "/products/" + random.nextInt(100), 200, 4_000, "ExampleBot/2.1");
        }

        String path = PATHS[random.nextInt(PATHS.length)];
        int status = path.equals("/old-page") ? 404 : random.nextInt(200) == 0 ? 500 : 200;

        return format("198.51.100." + (1 + random.nextInt(250)), time, "GET", path, status,
                500 + random.nextInt(20_000), "Mozilla/5.0");
    }

    private static String format(String address, OffsetDateTime time, String method, String path,
                                 int status, int bytes, String agent) {
        return address + " - - [" + TIME.format(time) + "] \"" + method + " " + path + " HTTP/1.1\" "
                + status + " " + bytes + " \"-\" \"" + agent + "\"";
    }
}
