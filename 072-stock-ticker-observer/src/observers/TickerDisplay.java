// 072-TickerDisplay.java
// Author: Furkan Yavuz Genç
// Description: Prints every change like the moving text of a stock ticker.

package observers;

import market.PriceChange;
import market.PriceObserver;

public class TickerDisplay implements PriceObserver {

    @Override
    public void onPriceChange(PriceChange change) {
        System.out.printf("  %-5s %9s  %s %6s%%%n", change.symbol(), change.newPrice(),
                change.isUp() ? "+" : "-", change.percent().abs());
    }
}
