// 081-ReceiptCheck.java
// Author: Furkan Yavuz Genç
// Description: Rejects larger expenses without a receipt before a person has
// to look at them.

package approval;

import java.math.BigDecimal;
import java.util.Optional;

public class ReceiptCheck extends Handler {

    private final BigDecimal limit;

    public ReceiptCheck(BigDecimal limit) {
        super("Receipt check");
        this.limit = limit;
    }

    @Override
    protected Optional<Verdict> examine(ExpenseRequest request) {

        if (request.hasReceipt() || request.amount().compareTo(limit) <= 0) {
            return Optional.empty();
        }

        return Optional.of(new Verdict(Decision.Status.REJECTED,
                "A receipt is required for more than " + limit + "."));
    }
}
