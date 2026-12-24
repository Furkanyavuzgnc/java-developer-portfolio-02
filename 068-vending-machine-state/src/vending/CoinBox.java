// 068-CoinBox.java
// Author: Furkan Yavuz Genç
// Description: The coins inside the machine. It finds out whether change can
// be paid with the coins that are really available.

package vending;

import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public class CoinBox {

    // Accepted coins in cents, sorted from large to small.
    public static final int[] COINS = {200, 100, 50, 20, 10};

    private final Map<Integer, Integer> coins = new TreeMap<>(Comparator.reverseOrder());

    public CoinBox(int countOfEachCoin) {
        for (int coin : COINS) {
            coins.put(coin, countOfEachCoin);
        }
    }

    public static boolean isAccepted(int coin) {

        for (int accepted : COINS) {
            if (accepted == coin) {
                return true;
            }
        }

        return false;
    }

    public void add(int coin) {
        coins.merge(coin, 1, Integer::sum);
    }

    public void remove(Map<Integer, Integer> change) {
        change.forEach((coin, count) -> coins.merge(coin, -count, Integer::sum));
    }

    public int total() {
        return coins.entrySet().stream().mapToInt(e -> e.getKey() * e.getValue()).sum();
    }

    // Find coins for the amount, preferring large coins. A simple greedy search
    // is not enough: for 60 cents with one 50 and three 20 coins, taking the 50
    // first leads to a dead end. The recursion goes back and tries fewer coins.
    public Optional<Map<Integer, Integer>> findChange(int amount) {

        Map<Integer, Integer> change = new TreeMap<>(Comparator.reverseOrder());
        return search(amount, 0, change) ? Optional.of(change) : Optional.empty();
    }

    private boolean search(int amount, int index, Map<Integer, Integer> change) {

        if (amount == 0) {
            return true;
        }
        if (index == COINS.length) {
            return false;
        }

        int coin = COINS[index];

        for (int count = Math.min(amount / coin, coins.get(coin)); count >= 0; count--) {

            if (search(amount - count * coin, index + 1, change)) {
                if (count > 0) {
                    change.put(coin, count);
                }
                return true;
            }
        }

        return false;
    }

    @Override
    public String toString() {

        StringBuilder text = new StringBuilder();
        coins.forEach((coin, count) -> text.append(count).append(" x ")
                .append(Money.format(coin)).append("   "));
        return text.toString().stripTrailing();
    }
}
