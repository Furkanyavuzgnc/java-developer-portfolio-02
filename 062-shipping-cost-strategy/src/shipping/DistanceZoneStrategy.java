// 062-DistanceZoneStrategy.java
// Author: Furkan Yavuz Genç
// Description: The distance selects a zone and the zone defines the price
// per kilogram.

package shipping;

import java.math.BigDecimal;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

public class DistanceZoneStrategy implements ShippingStrategy {

    // Maps the start of each zone (in km) to its price per kilogram.
    private final NavigableMap<Integer, BigDecimal> zones;

    public DistanceZoneStrategy(Map<Integer, BigDecimal> zones) {

        this.zones = new TreeMap<>(zones);

        if (!this.zones.containsKey(0)) {
            throw new IllegalArgumentException("The first zone must start at 0 km.");
        }
    }

    @Override
    public BigDecimal cost(Parcel parcel) {

        // floorEntry finds the zone with the largest start that is not too large.
        BigDecimal pricePerKg = zones.floorEntry(parcel.distanceKm()).getValue();
        return ShippingStrategy.money(pricePerKg.multiply(parcel.chargeableWeight()));
    }
}
