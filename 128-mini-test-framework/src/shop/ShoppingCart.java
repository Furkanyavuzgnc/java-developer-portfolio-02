// 128-ShoppingCart.java
// Author: Furkan Yavuz Genç
// Description: A small class that is tested by the example.

package shop;

import java.util.LinkedHashMap;
import java.util.Map;

public class ShoppingCart {

    private final Map<String, Integer> prices = new LinkedHashMap<>();

    public void add(String product, int cents) {
        if (cents <= 0) {
            throw new IllegalArgumentException("The price must be positive.");
        }
        prices.merge(product, cents, Integer::sum);
    }

    public int size() {
        return prices.size();
    }

    // From 100.00 on, there is a discount of 10 percent.
    public int total() {
        int sum = prices.values().stream().mapToInt(Integer::intValue).sum();
        return sum >= 10_000 ? sum * 9 / 10 : sum;
    }
}
