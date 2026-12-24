// 077-Sale.java
// Author: Furkan Yavuz Genç
// Description: One line of the sales data.

package sales;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Sale(LocalDate date, String region, String product, String channel,
                   int quantity, BigDecimal unitPrice) {

    public BigDecimal revenue() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
