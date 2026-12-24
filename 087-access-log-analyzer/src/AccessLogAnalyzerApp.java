// 087-AccessLogAnalyzerApp.java
// Author: Furkan Yavuz Genç
// Description: Prints a report for a log file. Without an argument it
// creates and analyzes an example log.

import logs.ExampleLog;
import logs.LogAnalyzer;
import logs.LogStatistics;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;

public class AccessLogAnalyzerApp {

    public static void main(String[] args) {

        System.out.println("===== ACCESS LOG ANALYZER =====");

        try {
            if (args.length > 0) {
                analyze(Path.of(args[0]));
                return;
            }

            Path example = Files.createTempFile("access", ".log");

            try {
                System.out.println("No file was given, so an example log with 200,000 lines is created.");
                ExampleLog.write(example, 200_000, 87);
                analyze(example);
            } finally {
                Files.deleteIfExists(example);
            }
        } catch (IOException | UncheckedIOException e) {
            System.out.println("Error: The file could not be read: " + e.getMessage());
        }
    }

    private static void analyze(Path file) throws IOException {

        long start = System.nanoTime();
        LogStatistics statistics = new LogAnalyzer().analyze(file);
        long milliseconds = (System.nanoTime() - start) / 1_000_000;

        System.out.printf(Locale.ROOT, "%nAnalyzed %.1f MB in %d ms%n", Files.size(file) / 1e6, milliseconds);

        if (statistics.requests() == 0) {
            System.out.println("There are no valid log lines in this file.");
            return;
        }

        System.out.println("Requests         : " + statistics.requests());
        System.out.println("Damaged lines    : " + statistics.damagedLines());
        System.out.println("Unique addresses : " + statistics.uniqueAddresses());
        System.out.printf(Locale.ROOT, "Transferred      : %.1f MB%n", statistics.bytes() / 1e6);
        System.out.printf(Locale.ROOT, "Error rate       : %.2f%%%n", statistics.errorRate() * 100);
        System.out.println("Requests by bots : " + statistics.bots());

        System.out.println("\nStatus codes:");
        new TreeMap<>(statistics.statuses()).forEach((status, count) ->
                System.out.printf("  %d  %8d%n", status, count));

        printTop("Most visited pages:", statistics.topPages(5));
        printTop("Most active addresses:", statistics.topAddresses(3));
        printTop("Missing pages (404):", statistics.topMissingPages(3));
        printHours(statistics.hours());

        System.out.println("\nWarnings:");
        List<String> warnings = statistics.warnings();
        System.out.println(warnings.isEmpty() ? "  none" : "  " + String.join("\n  ", warnings));
    }

    private static void printTop(String title, List<LogStatistics.Count> counts) {

        System.out.println("\n" + title);
        counts.forEach(count -> System.out.printf("  %8d  %s%n", count.amount(), count.name()));
    }

    private static void printHours(long[] hours) {

        long highest = Arrays.stream(hours).max().orElse(1);
        System.out.println("\nRequests by hour:");

        for (int hour = 0; hour < hours.length; hour++) {
            System.out.printf("  %02d %8d %s%n", hour, hours[hour], "#".repeat((int) (hours[hour] * 40 / highest)));
        }
    }
}
