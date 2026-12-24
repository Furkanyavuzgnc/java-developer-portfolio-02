// 072-PriceAlert.java
// Author: Furkan Yavuz Genç
// Description: Watches one symbol and reports only once when its price
// crosses a limit.

package observers;

import market.PriceChange;
import market.PriceObserver;
import market.StockExchange;
import market.Subscription;

import java.math.BigDecimal;

public class PriceAlert implements PriceObserver {

    private final BigDecimal limit;
    private final boolean waitingForRise;
    private final Subscription subscription;

    public PriceAlert(StockExchange exchange, String symbol, BigDecimal limit) {
        this.limit = limit;

        // The current price decides from which side the limit will be crossed.
        this.waitingForRise = exchange.price(symbol).compareTo(limit) < 0;
        this.subscription = exchange.subscribe(symbol, this);
    }

    @Override
    public void onPriceChange(PriceChange change) {

        int comparison = change.newPrice().compareTo(limit);
        boolean reached = waitingForRise ? comparison >= 0 : comparison <= 0;

        if (reached) {
            System.out.println("  *** ALERT: " + change.symbol() + (waitingForRise ? " rose to " : " fell to ")
                    + change.newPrice() + " (limit " + limit + ") ***");

            // The job is done, so this observer removes itself.
            subscription.cancel();
        }
    }
}
