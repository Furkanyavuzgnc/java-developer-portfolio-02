// 072-StockExchange.java
// Author: Furkan Yavuz Genç
// Description: The Subject of the Observer pattern: a virtual exchange with
// random prices. It does not know what its observers do.

package market;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

public class StockExchange {

    // This key collects observers that are interested in all symbols.
    private static final String ALL = "*";

    private final Map<String, BigDecimal> prices = new TreeMap<>();
    private final Map<String, List<PriceObserver>> observers = new LinkedHashMap<>();
    private final Random random;

    private int tick;

    public StockExchange(Random random) {
        this.random = random;
    }

    public void list(String symbol, String price) {
        prices.put(symbol, new BigDecimal(price));
    }

    public Map<String, BigDecimal> prices() {
        return Map.copyOf(prices);
    }

    public BigDecimal price(String symbol) {

        BigDecimal price = prices.get(symbol);

        if (price == null) {
            throw new IllegalArgumentException("Unknown symbol: " + symbol);
        }

        return price;
    }

    public Subscription subscribe(String symbol, PriceObserver observer) {
        price(symbol);
        return addObserver(symbol, observer);
    }

    public Subscription subscribeAll(PriceObserver observer) {
        return addObserver(ALL, observer);
    }

    private Subscription addObserver(String key, PriceObserver observer) {

        List<PriceObserver> list = observers.computeIfAbsent(key, _ -> new ArrayList<>());
        list.add(observer);
        return () -> list.remove(observer);
    }

    // One round of trading: every price moves by up to three percent.
    public void nextTick() {

        tick++;

        for (String symbol : List.copyOf(prices.keySet())) {

            double percent = random.nextGaussian() * 1.2;
            percent = Math.clamp(percent, -3, 3);

            BigDecimal factor = BigDecimal.valueOf(1 + percent / 100);
            BigDecimal price = prices.get(symbol).multiply(factor)
                    .setScale(2, RoundingMode.HALF_UP)
                    .max(new BigDecimal("0.01"));

            changePrice(symbol, price);
        }
    }

    // Set a price and notify the observers, but only for a real change.
    public void changePrice(String symbol, BigDecimal newPrice) {

        BigDecimal oldPrice = price(symbol);

        if (oldPrice.compareTo(newPrice) == 0) {
            return;
        }

        prices.put(symbol, newPrice);
        PriceChange change = new PriceChange(symbol, oldPrice, newPrice, tick);

        notifyObservers(symbol, change);
        notifyObservers(ALL, change);
    }

    private void notifyObservers(String key, PriceChange change) {

        // The copy allows observers to unsubscribe while they are notified.
        for (PriceObserver observer : List.copyOf(observers.getOrDefault(key, List.of()))) {
            try {
                observer.onPriceChange(change);
            } catch (RuntimeException e) {
                // One broken observer must not stop the others.
                System.out.println("  [exchange] An observer failed: " + e.getMessage());
            }
        }
    }
}
