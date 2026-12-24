// 081-BudgetCheck.java
// Author: Furkan Yavuz Genç
// Description: Protects the yearly budget of each category. It only watches
// and never approves anything.

package approval;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

public class BudgetCheck extends Handler {

    private final Map<ExpenseRequest.Category, BigDecimal> remaining = new EnumMap<>(ExpenseRequest.Category.class);

    public BudgetCheck(Map<ExpenseRequest.Category, BigDecimal> budgets) {
        super("Budget check");
        remaining.putAll(budgets);
    }

    @Override
    protected Optional<Verdict> examine(ExpenseRequest request) {

        BigDecimal left = remaining(request.category());

        if (request.amount().compareTo(left) <= 0) {
            return Optional.empty();
        }

        return Optional.of(new Verdict(Decision.Status.REJECTED,
                "Only " + left + " is left for " + request.category() + "."));
    }

    public BigDecimal remaining(ExpenseRequest.Category category) {
        return remaining.getOrDefault(category, BigDecimal.ZERO);
    }

    // Must be called after the approval, because a later handler may say no.
    public void book(ExpenseRequest request) {
        remaining.merge(request.category(), request.amount().negate(), BigDecimal::add);
    }
}
