// 072-PriceHistory.java
// Author: Furkan Yavuz Genç
// Description: Collects the prices of all symbols and draws them as a small
// text chart.

package observers;

import market.PriceChange;
import market.PriceObserver;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class PriceHistory implements PriceObserver {

    private static final int CHART_HEIGHT = 8;
    private static final int CHART_WIDTH = 60;

    private final Map<String, List<Double>> prices = new TreeMap<>();

    @Override
    public void onPriceChange(PriceChange change) {

        List<Double> list = prices.computeIfAbsent(change.symbol(), _ -> new ArrayList<>());

        // The first change also contains the start price.
        if (list.isEmpty()) {
            list.add(change.oldPrice().doubleValue());
        }

        list.add(change.newPrice().doubleValue());
    }

    public void draw(String symbol) {

        List<Double> all = prices.get(symbol);

        if (all == null) {
            System.out.println("There is no history for " + symbol + " yet.");
            return;
        }

        List<Double> shown = all.subList(Math.max(0, all.size() - CHART_WIDTH), all.size());
        double min = shown.stream().mapToDouble(Double::doubleValue).min().orElseThrow();
        double max = shown.stream().mapToDouble(Double::doubleValue).max().orElseThrow();

        for (int row = CHART_HEIGHT - 1; row >= 0; row--) {

            StringBuilder line = new StringBuilder();

            for (double price : shown) {
                int height = max == min ? 0 : (int) Math.round((price - min) / (max - min) * (CHART_HEIGHT - 1));
                line.append(height == row ? '*' : ' ');
            }

            String label = row == CHART_HEIGHT - 1 ? String.format(Locale.ROOT, "%.2f", max)
                    : row == 0 ? String.format(Locale.ROOT, "%.2f", min) : "";
            System.out.printf("  %9s |%s%n", label, line);
        }
    }
}
