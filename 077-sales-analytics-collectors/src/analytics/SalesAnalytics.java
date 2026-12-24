// 077-SalesAnalytics.java
// Author: Furkan Yavuz Genç
// Description: The reports. Each report reads the sales in a single stream.

package analytics;

import sales.Sale;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Month;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class SalesAnalytics {

    public record Summary(long orders, BigDecimal revenue, BigDecimal average,
                          BigDecimal median, BigDecimal percentile90) {
    }

    public record MonthRow(Month month, BigDecimal revenue, BigDecimal change, BigDecimal runningTotal) {
    }

    private final List<Sale> sales;

    public SalesAnalytics(List<Sale> sales) {
        this.sales = List.copyOf(sales);
    }

    public Summary summary() {

        // Two nested teeing calls calculate four values in one pass.
        return sales.stream().collect(Collectors.teeing(
                Collectors.teeing(Collectors.counting(), MoreCollectors.summingMoney(Sale::revenue), Map::entry),
                Collectors.teeing(MoreCollectors.percentile(50, Sale::revenue),
                        MoreCollectors.percentile(90, Sale::revenue), Map::entry),
                (totals, percentiles) -> new Summary(totals.getKey(), totals.getValue(),
                        totals.getValue().divide(BigDecimal.valueOf(totals.getKey()), 2, RoundingMode.HALF_UP),
                        percentiles.getKey(), percentiles.getValue())));
    }

    public Map<String, BigDecimal> productShares() {
        return sales.stream().collect(MoreCollectors.shares(Sale::product, Sale::revenue));
    }

    public TreeMap<String, TreeMap<String, BigDecimal>> regionByChannel() {
        return sales.stream().collect(MoreCollectors.pivot(Sale::region, Sale::channel, Sale::revenue));
    }

    // The best sales of every region: a custom collector inside of groupingBy.
    public Map<String, List<Sale>> topSalesByRegion(int n) {

        return sales.stream().collect(Collectors.groupingBy(Sale::region, TreeMap::new,
                MoreCollectors.top(n, Comparator.comparing(Sale::revenue).thenComparing(Sale::date))));
    }

    public List<MonthRow> monthlyTrend() {

        Map<Month, BigDecimal> revenues = sales.stream().collect(Collectors.groupingBy(
                sale -> sale.date().getMonth(), () -> new EnumMap<>(Month.class),
                MoreCollectors.summingMoney(Sale::revenue)));

        // The change needs the previous month, so a simple loop is clearer here.
        List<MonthRow> rows = new ArrayList<>();
        BigDecimal previous = null;
        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<Month, BigDecimal> entry : revenues.entrySet()) {

            BigDecimal revenue = entry.getValue();
            total = total.add(revenue);

            BigDecimal change = previous == null || previous.signum() == 0 ? null
                    : revenue.subtract(previous).multiply(BigDecimal.valueOf(100))
                    .divide(previous, 1, RoundingMode.HALF_UP);

            rows.add(new MonthRow(entry.getKey(), revenue, change, total));
            previous = revenue;
        }

        return rows;
    }

    // Parallel streams use the combiner of the collectors. The result must be equal.
    public boolean parallelGivesSameResult() {

        BigDecimal parallel = sales.parallelStream().collect(MoreCollectors.summingMoney(Sale::revenue));
        return parallel.compareTo(summary().revenue()) == 0;
    }
}
