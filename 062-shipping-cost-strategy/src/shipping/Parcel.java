// 062-Parcel.java
// Author: Furkan Yavuz Genç
// Description: A parcel with its weight, size, distance and the value of the
// order inside.

package shipping;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record Parcel(BigDecimal weightKg, int lengthCm, int widthCm, int heightCm,
                     int distanceKm, BigDecimal orderValue) {

    // Couriers assume that 5000 cubic centimeters weigh one kilogram.
    private static final BigDecimal VOLUME_DIVISOR = new BigDecimal("5000");

    public Parcel {

        if (weightKg.signum() <= 0 || lengthCm <= 0 || widthCm <= 0 || heightCm <= 0) {
            throw new IllegalArgumentException("Weight and size must be positive.");
        }

        if (distanceKm < 0 || orderValue.signum() < 0) {
            throw new IllegalArgumentException("Distance and order value cannot be negative.");
        }
    }

    public BigDecimal volumetricWeight() {

        BigDecimal volume = BigDecimal.valueOf((long) lengthCm * widthCm)
                .multiply(BigDecimal.valueOf(heightCm));
        return volume.divide(VOLUME_DIVISOR, 2, RoundingMode.HALF_UP);
    }

    // A large but light parcel is charged by its volume.
    public BigDecimal chargeableWeight() {
        return weightKg.max(volumetricWeight());
    }
}
