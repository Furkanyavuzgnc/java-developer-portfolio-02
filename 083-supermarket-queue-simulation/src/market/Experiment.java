// 083-Experiment.java
// Author: Furkan Yavuz Genç
// Description: Repeats a simulated day many times, because the result of one
// random day says very little.

package market;

import java.util.List;
import java.util.function.ToDoubleFunction;
import java.util.stream.LongStream;

public final class Experiment {

    private static final int DAYS = 200;

    private Experiment() {
    }

    // Every day has its own seed, so the days can be simulated in parallel.
    public static Report average(Settings settings) {

        List<Report> reports = LongStream.range(0, DAYS).parallel()
                .mapToObj(day -> new Supermarket(settings, day * 1_000).run())
                .toList();

        return new Report(
                (int) Math.round(mean(reports, Report::customers)),
                mean(reports, Report::averageWait),
                mean(reports, Report::wait95),
                mean(reports, Report::longestWait),
                (int) Math.round(mean(reports, Report::longestQueue)),
                mean(reports, Report::utilization),
                mean(reports, Report::closingDelay));
    }

    private static double mean(List<Report> reports, ToDoubleFunction<Report> value) {
        return reports.stream().mapToDouble(value).average().orElse(0);
    }

    // Find the smallest number of checkouts that keeps the average wait short.
    public static int checkoutsNeeded(Settings settings, double maxAverageWait) {

        for (int checkouts = 1; checkouts <= 50; checkouts++) {
            if (average(settings.withCheckouts(checkouts)).averageWait() <= maxAverageWait) {
                return checkouts;
            }
        }

        throw new IllegalArgumentException("Even 50 checkouts are not enough.");
    }
}
