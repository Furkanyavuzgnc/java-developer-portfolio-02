// 094-RenewalService.java
// Author: Furkan Yavuz Genç
// Description: The logic that is tested: renews due subscriptions, repeats
// failed payments and finally cancels.

package billing;

import java.time.Clock;
import java.time.LocalDate;

public class RenewalService {

    // Wait 1, 3 and 5 days before the next attempts, then cancel.
    private static final int[] RETRY_DAYS = {1, 3, 5};

    private final SubscriptionStore store;
    private final PaymentGateway gateway;
    private final Notifier notifier;
    private final Clock clock;

    // All dependencies come from outside. This makes the class testable.
    public RenewalService(SubscriptionStore store, PaymentGateway gateway, Notifier notifier, Clock clock) {
        this.store = store;
        this.gateway = gateway;
        this.notifier = notifier;
        this.clock = clock;
    }

    public record Summary(int renewed, int failed, int cancelled, int postponed) {
    }

    public Summary renewDueSubscriptions() {

        LocalDate today = LocalDate.now(clock);
        int renewed = 0;
        int failed = 0;
        int cancelled = 0;
        int postponed = 0;

        for (Subscription subscription : store.findDue(today)) {

            if (!subscription.isDue(today)) {
                continue;
            }

            try {
                Subscription result = renew(subscription, today);

                switch (result.status()) {
                    case ACTIVE -> renewed++;
                    case PAST_DUE -> failed++;
                    case CANCELLED -> cancelled++;
                }
            } catch (PaymentGateway.GatewayException e) {
                // A technical problem is not the fault of the customer. Nothing
                // is changed, and the next run uses the same key again.
                postponed++;
            }
        }

        return new Summary(renewed, failed, cancelled, postponed);
    }

    private Subscription renew(Subscription subscription, LocalDate today) throws PaymentGateway.GatewayException {

        // Each attempt has its own key, but repeating an attempt does not.
        String key = subscription.id() + "-" + (subscription.paidPeriods() + 1)
                + "-" + subscription.failedAttempts();

        PaymentGateway.Result payment = gateway.charge(subscription.id(), subscription.plan().price(), key);

        Subscription result;
        String message;

        if (payment == PaymentGateway.Result.PAID) {
            result = subscription.paid();
            message = "Thank you! Your subscription is active until " + result.nextAttempt() + ".";
        } else if (subscription.failedAttempts() < RETRY_DAYS.length) {
            LocalDate retryOn = today.plusDays(RETRY_DAYS[subscription.failedAttempts()]);
            result = subscription.paymentFailed(retryOn);
            message = "The payment failed. We will try again on " + retryOn + ".";
        } else {
            result = subscription.cancelled();
            message = "Your subscription was cancelled because of unpaid bills.";
        }

        // Save first: a missing email is better than a second payment.
        store.save(result);
        notifier.send(subscription.email(), message);
        return result;
    }
}
