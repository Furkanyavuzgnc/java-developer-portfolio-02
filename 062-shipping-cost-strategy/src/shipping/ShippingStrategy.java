// 062-ShippingStrategy.java
// Author: Furkan Yavuz Genç
// Description: The Strategy interface: every implementation is one way to
// calculate a shipping price. Small extras can be added with default
// methods.

package shipping;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.function.Predicate;

@FunctionalInterface
public interface ShippingStrategy {

    BigDecimal cost(Parcel parcel);

    // Money always has two decimals. HALF_UP is the usual rounding for prices.
    static BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    // Return a new strategy that adds a percentage to this one.
    default ShippingStrategy withSurcharge(int percent) {

        BigDecimal factor = BigDecimal.ONE.add(BigDecimal.valueOf(percent).movePointLeft(2));
        return parcel -> money(cost(parcel).multiply(factor));
    }

    // Return a new strategy that is free when the condition is true.
    default ShippingStrategy freeWhen(Predicate<Parcel> condition) {
        return parcel -> condition.test(parcel) ? money(BigDecimal.ZERO) : cost(parcel);
    }

    default ShippingStrategy atLeast(String minimum) {

        BigDecimal lowest = new BigDecimal(minimum);
        return parcel -> money(cost(parcel).max(lowest));
    }
}
