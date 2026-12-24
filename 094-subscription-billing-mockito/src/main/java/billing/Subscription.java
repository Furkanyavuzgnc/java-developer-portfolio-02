// 094-Subscription.java
// Author: Furkan Yavuz Genç
// Description: An immutable subscription. Every change creates a new object.

package billing;

import java.time.LocalDate;

public record Subscription(String id, String email, Plan plan, LocalDate startedOn, int paidPeriods,
                           Status status, int failedAttempts, LocalDate nextAttempt) {

    public enum Status {
        ACTIVE, PAST_DUE, CANCELLED
    }

    // The first period was already paid when the subscription was created.
    public static Subscription start(String id, String email, Plan plan, LocalDate today) {
        return new Subscription(id, email, plan, today, 1, Status.ACTIVE, 0, plan.renewalDate(today, 1));
    }

    public Subscription paid() {
        int periods = paidPeriods + 1;
        return new Subscription(id, email, plan, startedOn, periods, Status.ACTIVE, 0,
                plan.renewalDate(startedOn, periods));
    }

    public Subscription paymentFailed(LocalDate retryOn) {
        return new Subscription(id, email, plan, startedOn, paidPeriods, Status.PAST_DUE,
                failedAttempts + 1, retryOn);
    }

    public Subscription cancelled() {
        return new Subscription(id, email, plan, startedOn, paidPeriods, Status.CANCELLED,
                failedAttempts, nextAttempt);
    }

    public boolean isDue(LocalDate today) {
        return status != Status.CANCELLED && !nextAttempt.isAfter(today);
    }
}
