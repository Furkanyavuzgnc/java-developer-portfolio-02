// 094-BillingDemo.java
// Author: Furkan Yavuz Genç
// Description: Simulates several months with a payment provider that
// declines some cards.

package billing;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class BillingDemo {

    private static final class MemoryStore implements SubscriptionStore {

        private final Map<String, Subscription> subscriptions = new TreeMap<>();

        @Override
        public List<Subscription> findDue(LocalDate today) {
            return subscriptions.values().stream().filter(subscription -> subscription.isDue(today)).toList();
        }

        @Override
        public void save(Subscription subscription) {
            subscriptions.put(subscription.id(), subscription);
        }
    }

    public static void main(String[] args) {

        System.out.println("===== SUBSCRIPTION BILLING DEMO =====");

        LocalDate start = LocalDate.of(2026, 1, 31);
        MemoryStore store = new MemoryStore();
        store.save(Subscription.start("ada", "ada@example.com", Plan.MONTHLY, start));
        store.save(Subscription.start("bob", "bob@example.com", Plan.MONTHLY, start));
        store.save(Subscription.start("cem", "cem@example.com", Plan.MONTHLY, start));

        for (LocalDate day = start.plusDays(1); day.isBefore(LocalDate.of(2026, 5, 1)); day = day.plusDays(1)) {

            LocalDate today = day;
            Clock clock = Clock.fixed(today.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
            Notifier notifier = (email, message) -> System.out.println(today + "  " + email + ": " + message);

            new RenewalService(store, (id, amount, _) -> pay(id, amount, today), notifier, clock)
                    .renewDueSubscriptions();
        }

        System.out.println("\nFinal state:");
        store.subscriptions.values().forEach(subscription -> System.out.println("  " + subscription.id() + ": "
                + subscription.status() + ", " + subscription.paidPeriods() + " paid periods"));
    }

    // Bob has a new card since March 3, Cem's card never works.
    private static PaymentGateway.Result pay(String id, BigDecimal amount, LocalDate today) {

        boolean works = switch (id) {
            case "bob" -> !today.isBefore(LocalDate.of(2026, 3, 3));
            case "cem" -> false;
            default -> amount.signum() > 0;
        };

        return works ? PaymentGateway.Result.PAID : PaymentGateway.Result.DECLINED;
    }
}
