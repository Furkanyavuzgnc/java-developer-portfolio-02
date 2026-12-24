// 077-MoreCollectors.java
// Author: Furkan Yavuz Genç
// Description: Custom collectors that are missing in the Java library: money
// sums, top lists, percentiles, shares and pivot tables.

package analytics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collector;
import java.util.stream.Collectors;

public final class MoreCollectors {

    private MoreCollectors() {
    }

    // BigDecimal is immutable, so a one-element array is the mutable container.
    public static <T> Collector<T, ?, BigDecimal> summingMoney(Function<? super T, BigDecimal> amount) {

        return Collector.of(
                () -> new BigDecimal[]{BigDecimal.ZERO},            // supplier: a new container
                (sum, item) -> sum[0] = sum[0].add(amount.apply(item)), // accumulator: add one item
                (left, right) -> {                                  // combiner: join two threads
                    left[0] = left[0].add(right[0]);
                    return left;
                },
                sum -> sum[0]);                                     // finisher: read the result
    }

    // Keep only the n largest items. The queue never contains more than n + 1
    // items, so this works for very long streams without sorting everything.
    public static <T> Collector<T, ?, List<T>> top(int n, Comparator<? super T> order) {

        if (n < 1) {
            throw new IllegalArgumentException("n must be positive.");
        }

        return Collector.of(
                () -> new PriorityQueue<T>(order),
                (queue, item) -> addLimited(queue, item, n),
                (left, right) -> {
                    right.forEach(item -> addLimited(left, item, n));
                    return left;
                },
                queue -> {
                    List<T> result = new ArrayList<>(queue);
                    result.sort(order.reversed());
                    return result;
                });
    }

    private static <T> void addLimited(PriorityQueue<T> queue, T item, int limit) {

        queue.add(item);

        if (queue.size() > limit) {
            queue.poll();
        }
    }

    // The value below which the given percentage of all items lies (nearest rank).
    public static <T> Collector<T, ?, BigDecimal> percentile(int percent, Function<? super T, BigDecimal> value) {

        return Collectors.collectingAndThen(Collectors.mapping(value, Collectors.toList()), values -> {

            if (values.isEmpty()) {
                return BigDecimal.ZERO;
            }

            List<BigDecimal> sorted = values.stream().map(BigDecimal.class::cast).sorted().toList();
            int rank = (int) Math.ceil(percent / 100.0 * sorted.size());
            return sorted.get(Math.max(0, rank - 1));
        });
    }

    // The share of each group in percent, sorted from large to small.
    public static <T> Collector<T, ?, Map<String, BigDecimal>> shares(
            Function<? super T, String> group, Function<? super T, BigDecimal> amount) {

        // teeing sends every item to two collectors and combines both results.
        return Collectors.teeing(
                Collectors.groupingBy(group, summingMoney(amount)),
                summingMoney(amount),
                MoreCollectors::toShares);
    }

    private static Map<String, BigDecimal> toShares(Map<String, BigDecimal> groups, BigDecimal total) {

        Map<String, BigDecimal> shares = new LinkedHashMap<>();

        groups.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .forEach(entry -> shares.put(entry.getKey(), total.signum() == 0 ? BigDecimal.ZERO
                        : entry.getValue().multiply(BigDecimal.valueOf(100))
                        .divide(total, 1, RoundingMode.HALF_UP)));

        return shares;
    }

    // Two grouping levels: row -> column -> sum.
    public static <T, R extends Comparable<R>, C extends Comparable<C>>
    Collector<T, ?, TreeMap<R, TreeMap<C, BigDecimal>>> pivot(
            Function<? super T, R> row, Function<? super T, C> column, Function<? super T, BigDecimal> amount) {

        return Collectors.groupingBy(row, TreeMap::new,
                Collectors.groupingBy(column, TreeMap::new, summingMoney(amount)));
    }
}
