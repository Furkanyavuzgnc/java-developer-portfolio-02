// 062-FlatRateStrategy.java
// Author: Furkan Yavuz Genç
// Description: The same price for every parcel up to a maximum weight.

package shipping;

import java.math.BigDecimal;

public class FlatRateStrategy implements ShippingStrategy {

    private final BigDecimal price;
    private final BigDecimal maxWeight;

    public FlatRateStrategy(String price, String maxWeight) {
        this.price = new BigDecimal(price);
        this.maxWeight = new BigDecimal(maxWeight);
    }

    @Override
    public BigDecimal cost(Parcel parcel) {

        if (parcel.weightKg().compareTo(maxWeight) > 0) {
            throw new UnsupportedOperationException("only up to " + maxWeight + " kg");
        }

        return ShippingStrategy.money(price);
    }
}
