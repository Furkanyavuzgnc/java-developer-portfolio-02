// 062-ShippingCalculator.java
// Author: Furkan Yavuz Genç
// Description: The context of the Strategy pattern. It knows all delivery
// options by name but not how they calculate their price.

package shipping;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ShippingCalculator {

    // The price is empty when the option does not accept the parcel.
    public record Quote(String option, Optional<BigDecimal> price, String note) {
    }

    private final Map<String, ShippingStrategy> options = new LinkedHashMap<>();

    public ShippingCalculator register(String name, ShippingStrategy strategy) {
        options.put(name, strategy);
        return this;
    }

    public List<Quote> quotes(Parcel parcel) {

        return options.entrySet().stream()
                .map(option -> quote(option.getKey(), option.getValue(), parcel))
                .toList();
    }

    public Optional<Quote> cheapest(Parcel parcel) {

        return quotes(parcel).stream()
                .filter(quote -> quote.price().isPresent())
                .min(Comparator.comparing(quote -> quote.price().get()));
    }

    private Quote quote(String name, ShippingStrategy strategy, Parcel parcel) {

        try {
            return new Quote(name, Optional.of(strategy.cost(parcel)), "");
        } catch (UnsupportedOperationException e) {
            return new Quote(name, Optional.empty(), e.getMessage());
        }
    }
}
