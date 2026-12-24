// 072-PriceChange.java
// Author: Furkan Yavuz Genç
// Description: The event that is sent to every observer when a price
// changes.

package market;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record PriceChange(String symbol, BigDecimal oldPrice, BigDecimal newPrice, int tick) {

    public BigDecimal percent() {
        return newPrice.subtract(oldPrice)
                .multiply(BigDecimal.valueOf(100))
                .divide(oldPrice, 2, RoundingMode.HALF_UP);
    }

    public boolean isUp() {
        return newPrice.compareTo(oldPrice) > 0;
    }
}
