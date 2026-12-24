// 112-Offer.java
// Author: Furkan Yavuz Genç
// Description: One offer of a provider.

package trip;

import java.math.BigDecimal;

public record Offer(String provider, String kind, String description, BigDecimal price) {
}
