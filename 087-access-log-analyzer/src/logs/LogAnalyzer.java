// 087-LogAnalyzer.java
// Author: Furkan Yavuz Genç
// Description: Reads a log file line by line and feeds the statistics. Files
// that end with .gz are unpacked on the fly.

package logs;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

public class LogAnalyzer {

    private final LogParser parser = new LogParser();

    public LogStatistics analyze(Path file) throws IOException {

        LogStatistics statistics = new LogStatistics();

        // lines() is lazy: only one line is in memory at a time. ISO-8859-1
        // accepts every byte, so strange requests cannot stop the analysis.
        try (InputStream input = open(file);
             Stream<String> lines = new BufferedReader(
                     new InputStreamReader(input, StandardCharsets.ISO_8859_1)).lines()) {

            lines.filter(line -> !line.isBlank()).forEach(line ->
                    parser.parse(line).ifPresentOrElse(statistics::add, statistics::addDamagedLine));
        }

        return statistics;
    }

    private static InputStream open(Path file) throws IOException {
        InputStream input = Files.newInputStream(file);
        return file.toString().endsWith(".gz") ? new GZIPInputStream(input) : input;
    }
}
