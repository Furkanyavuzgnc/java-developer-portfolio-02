// 094-Plan.java
// Author: Furkan Yavuz Genç
// Description: The plans that customers can subscribe to.

package billing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;

public enum Plan {

    MONTHLY(new BigDecimal("9.99"), Period.ofMonths(1)),
    YEARLY(new BigDecimal("99.00"), Period.ofYears(1));

    private final BigDecimal price;
    private final Period period;

    Plan(BigDecimal price, Period period) {
        this.price = price;
        this.period = period;
    }

    public BigDecimal price() {
        return price;
    }

    // Always calculate from the first day. Adding one month again and again
    // would move a subscription from January 31 to the 28th of every month.
    public LocalDate renewalDate(LocalDate startedOn, int paidPeriods) {
        return startedOn.plus(period.multipliedBy(paidPeriods));
    }
}
