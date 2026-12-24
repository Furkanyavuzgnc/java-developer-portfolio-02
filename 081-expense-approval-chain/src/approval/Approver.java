// 081-Approver.java
// Author: Furkan Yavuz Genç
// Description: A person who may approve expenses up to a personal limit.

package approval;

import java.math.BigDecimal;
import java.util.Optional;

public class Approver extends Handler {

    private final BigDecimal limit;

    public Approver(String title, BigDecimal limit) {
        super(title);
        this.limit = limit;
    }

    public BigDecimal limit() {
        return limit;
    }

    @Override
    protected Optional<Verdict> examine(ExpenseRequest request) {

        if (request.amount().compareTo(limit) > 0) {
            return Optional.empty();
        }

        // Nobody may approve their own expenses.
        if (request.employee().equalsIgnoreCase(name())) {
            return Optional.empty();
        }

        return Optional.of(new Verdict(Decision.Status.APPROVED, "Within the limit of " + limit + "."));
    }
}
