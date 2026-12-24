// 087-LogStatistics.java
// Author: Furkan Yavuz Genç
// Description: Collects numbers while the lines are passing by. The lines
// themselves are never stored.

package logs;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class LogStatistics {

    public record Count(String name, long amount) {
    }

    // Requests of one address within a single minute.
    private record MinuteKey(String address, long minute) {
    }

    private final Map<String, Long> pages = new HashMap<>();
    private final Map<String, Long> addresses = new HashMap<>();
    private final Map<String, Long> missingPages = new HashMap<>();
    private final Map<String, Long> failedLogins = new HashMap<>();
    private final Map<Integer, Long> statuses = new TreeMap<>();
    private final Map<String, Long> busiestMinutes = new HashMap<>();
    private final Map<MinuteKey, Long> currentMinute = new HashMap<>();
    private final long[] hours = new long[24];

    private long lastMinute;
    private long requests;
    private long damagedLines;
    private long errors;
    private long bytes;
    private long bots;

    public void addDamagedLine() {
        damagedLines++;
    }

    public void add(LogEntry entry) {

        requests++;
        bytes += entry.bytes();
        hours[entry.time().getHour()]++;

        pages.merge(entry.path(), 1L, Long::sum);
        addresses.merge(entry.address(), 1L, Long::sum);
        statuses.merge(entry.status(), 1L, Long::sum);

        if (entry.isError()) {
            errors++;
        }
        if (entry.status() == 404) {
            missingPages.merge(entry.path(), 1L, Long::sum);
        }
        if (entry.status() == 401) {
            failedLogins.merge(entry.address(), 1L, Long::sum);
        }
        if (entry.userAgent().toLowerCase(Locale.ROOT).contains("bot")) {
            bots++;
        }

        countMinute(entry);
    }

    // Logs are almost sorted by time. Old minutes are therefore forgotten,
    // which keeps the memory small even for very large files.
    private void countMinute(LogEntry entry) {

        long minute = entry.time().toEpochSecond() / 60;

        if (minute > lastMinute) {
            lastMinute = minute;
            currentMinute.keySet().removeIf(key -> key.minute() < minute - 1);
        }

        long count = currentMinute.merge(new MinuteKey(entry.address(), minute), 1L, Long::sum);
        busiestMinutes.merge(entry.address(), count, Math::max);
    }

    private static List<Count> top(Map<String, Long> counts, int limit, long minimum) {

        return counts.entrySet().stream()
                .filter(entry -> entry.getValue() >= minimum)
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(limit)
                .map(entry -> new Count(entry.getKey(), entry.getValue()))
                .toList();
    }

    public List<Count> topPages(int limit) {
        return top(pages, limit, 1);
    }

    public List<Count> topAddresses(int limit) {
        return top(addresses, limit, 1);
    }

    public List<Count> topMissingPages(int limit) {
        return top(missingPages, limit, 1);
    }

    // Addresses that behave like an attack or a badly written program.
    public List<String> warnings() {

        List<String> warnings = new ArrayList<>();

        top(failedLogins, 5, 20).forEach(count ->
                warnings.add(count.name() + " failed to log in " + count.amount() + " times"));
        top(busiestMinutes, 5, 100).forEach(count ->
                warnings.add(count.name() + " sent " + count.amount() + " requests in one minute"));

        return warnings;
    }

    public Map<Integer, Long> statuses() {
        return Map.copyOf(statuses);
    }

    public long[] hours() {
        return hours.clone();
    }

    public long requests() {
        return requests;
    }

    public long damagedLines() {
        return damagedLines;
    }

    public long bytes() {
        return bytes;
    }

    public long bots() {
        return bots;
    }

    public int uniqueAddresses() {
        return addresses.size();
    }

    public double errorRate() {
        return requests == 0 ? 0 : (double) errors / requests;
    }
}
