// 081-Decision.java
// Author: Furkan Yavuz Genç
// Description: The final answer for a request and the steps that led to it.

package approval;

import java.util.List;

public record Decision(ExpenseRequest request, Status status, String decidedBy,
                       String explanation, List<String> trail) {

    public enum Status {
        APPROVED, REJECTED
    }
}
