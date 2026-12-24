// 081-ApprovalOffice.java
// Author: Furkan Yavuz Genç
// Description: Builds the chain, numbers the requests and keeps the history
// of all decisions.

package approval;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ApprovalOffice {

    private final BudgetCheck budgetCheck = new BudgetCheck(Map.of(
            ExpenseRequest.Category.TRAVEL, new BigDecimal("20000"),
            ExpenseRequest.Category.TRAINING, new BigDecimal("8000"),
            ExpenseRequest.Category.HARDWARE, new BigDecimal("60000"),
            ExpenseRequest.Category.OTHER, new BigDecimal("3000")));

    // The order is important: cheap automatic checks come first.
    private final Handler first = Handler.chain(
            new ReceiptCheck(new BigDecimal("50")),
            budgetCheck,
            new Approver("Team Lead", new BigDecimal("500")),
            new Approver("Department Manager", new BigDecimal("5000")),
            new Approver("Finance Director", new BigDecimal("25000")));

    private final List<Decision> history = new ArrayList<>();

    public Decision submit(String employee, ExpenseRequest.Category category, BigDecimal amount,
                           String reason, boolean hasReceipt) {

        Decision decision = first.handle(new ExpenseRequest(history.size() + 1, employee, category,
                amount, reason, hasReceipt));

        if (decision.status() == Decision.Status.APPROVED) {
            budgetCheck.book(decision.request());
        }

        history.add(decision);
        return decision;
    }

    public BigDecimal remainingBudget(ExpenseRequest.Category category) {
        return budgetCheck.remaining(category);
    }

    public List<Decision> history() {
        return List.copyOf(history);
    }

    // Follow the links to show the current chain.
    public List<String> chainDescription() {

        List<String> names = new ArrayList<>();

        for (Handler handler = first; handler != null; handler = handler.next()) {
            names.add(handler instanceof Approver approver
                    ? handler.name() + " (up to " + approver.limit() + ")" : handler.name());
        }

        return names;
    }
}
