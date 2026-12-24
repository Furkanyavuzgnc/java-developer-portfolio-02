// 072-Portfolio.java
// Author: Furkan Yavuz Genç
// Description: Knows how many shares the user owns and updates their value
// with every price change.

package observers;

import market.PriceChange;
import market.PriceObserver;
import market.StockExchange;
import market.Subscription;

import java.math.BigDecimal;
import java.util.Map;
import java.util.TreeMap;

public class Portfolio implements PriceObserver {

    private static final class Position {

        private int shares;
        private BigDecimal cost = BigDecimal.ZERO;
        private BigDecimal lastPrice;
        private Subscription subscription;
    }

    private final Map<String, Position> positions = new TreeMap<>();

    // Subscribe to a symbol when its first shares are bought.
    public void buy(StockExchange exchange, String symbol, int shares) {

        BigDecimal price = exchange.price(symbol);

        Position position = positions.computeIfAbsent(symbol, _ -> {
            Position created = new Position();
            created.subscription = exchange.subscribe(symbol, this);
            return created;
        });

        position.shares += shares;
        position.cost = position.cost.add(price.multiply(BigDecimal.valueOf(shares)));
        position.lastPrice = price;
    }

    // Sell everything. Prices of this symbol are not interesting anymore.
    public BigDecimal sellAll(String symbol) {

        Position position = positions.remove(symbol);

        if (position == null) {
            throw new IllegalArgumentException("You do not own " + symbol + ".");
        }

        position.subscription.cancel();
        return valueOf(position).subtract(position.cost);
    }

    @Override
    public void onPriceChange(PriceChange change) {
        positions.get(change.symbol()).lastPrice = change.newPrice();
    }

    private static BigDecimal valueOf(Position position) {
        return position.lastPrice.multiply(BigDecimal.valueOf(position.shares));
    }

    public void print() {

        if (positions.isEmpty()) {
            System.out.println("Your portfolio is empty.");
            return;
        }

        BigDecimal total = BigDecimal.ZERO;
        System.out.printf("  %-6s %7s %12s %12s%n", "Symbol", "Shares", "Value", "Profit");

        for (Map.Entry<String, Position> entry : positions.entrySet()) {

            Position position = entry.getValue();
            BigDecimal value = valueOf(position);
            BigDecimal profit = value.subtract(position.cost);
            total = total.add(profit);

            System.out.printf("  %-6s %7d %12s %12s%n", entry.getKey(), position.shares, value, profit);
        }

        System.out.println("  Total profit: " + total);
    }
}
