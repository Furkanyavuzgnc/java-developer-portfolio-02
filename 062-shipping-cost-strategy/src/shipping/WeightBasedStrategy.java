// 062-WeightBasedStrategy.java
// Author: Furkan Yavuz Genç
// Description: A base price plus a price for each started kilogram of the
// chargeable weight.

package shipping;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class WeightBasedStrategy implements ShippingStrategy {

    private final BigDecimal basePrice;
    private final BigDecimal pricePerKg;

    public WeightBasedStrategy(String basePrice, String pricePerKg) {
        this.basePrice = new BigDecimal(basePrice);
        this.pricePerKg = new BigDecimal(pricePerKg);
    }

    @Override
    public BigDecimal cost(Parcel parcel) {

        // 2.1 kg is charged like 3 kg.
        BigDecimal kilograms = parcel.chargeableWeight().setScale(0, RoundingMode.CEILING);
        return ShippingStrategy.money(basePrice.add(pricePerKg.multiply(kilograms)));
    }
}
