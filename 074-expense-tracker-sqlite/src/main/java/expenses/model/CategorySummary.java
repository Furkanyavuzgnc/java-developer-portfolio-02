// 074-CategorySummary.java
// Author: Furkan Yavuz Genç
// Description: One line of the monthly report: the total of a category and
// its budget, if there is one.

package expenses.model;

public record CategorySummary(String category, int count, long cents, Long budgetCents) {

    public boolean isOverBudget() {
        return budgetCents != null && cents > budgetCents;
    }
}
