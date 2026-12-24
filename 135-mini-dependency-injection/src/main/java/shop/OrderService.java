// 135-OrderService.java
// Author: Furkan Yavuz Genç
// Description: Needs many other components, but creates none of them.

package shop;

import inject.Component;
import inject.Named;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Component
public class OrderService {

    private final OrderRepository repository;
    private final List<Notifier> notifiers;
    private final Clock clock;
    private final String currency;

    // The class does not know how many kinds of notifiers exist.
    public OrderService(OrderRepository repository, List<Notifier> notifiers, Clock clock,
                        @Named("currency") String currency) {
        this.repository = repository;
        this.notifiers = notifiers;
        this.clock = clock;
        this.currency = currency;
    }

    public void order(String customer, Cart cart) {
        String text = String.format(Locale.ROOT, "%s: %s for %.2f %s", LocalDate.now(clock),
                String.join(", ", cart.products()), cart.cents() / 100.0, currency);
        repository.save(text);
        notifiers.forEach(notifier -> notifier.send(customer, text));
    }
}
