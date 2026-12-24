// 112-TripRequest.java
// Author: Furkan Yavuz Genç
// Description: What the user is looking for.

package trip;

import java.time.LocalDate;

public record TripRequest(String from, String to, LocalDate start, int nights, int travelers) {

    public TripRequest {
        if (from.isBlank() || to.isBlank() || from.equalsIgnoreCase(to)) {
            throw new IllegalArgumentException("Two different cities are required.");
        }
        if (nights < 1 || nights > 60 || travelers < 1 || travelers > 9) {
            throw new IllegalArgumentException("Allowed are 1-60 nights and 1-9 travelers.");
        }
    }
}
