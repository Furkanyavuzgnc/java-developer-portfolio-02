// 081-ExpenseRequest.java
// Author: Furkan Yavuz Genç
// Description: An expense request of an employee.

package approval;

import java.math.BigDecimal;

public record ExpenseRequest(int number, String employee, Category category, BigDecimal amount,
                             String reason, boolean hasReceipt) {

    public enum Category {
        TRAVEL, TRAINING, HARDWARE, OTHER
    }

    public ExpenseRequest {

        if (employee.isBlank() || reason.isBlank()) {
            throw new IllegalArgumentException("The employee and the reason cannot be empty.");
        }
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("The amount must be positive.");
        }
    }
}
