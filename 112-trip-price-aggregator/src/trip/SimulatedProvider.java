// 112-SimulatedProvider.java
// Author: Furkan Yavuz Genç
// Description: A provider with invented prices, delays and failures.

package trip;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class SimulatedProvider implements Provider {

    private final String name;
    private final String kind;
    private final int basePrice;
    private final long delayMillis;
    private final int failures;
    private final Executor executor;
    private final AtomicInteger calls = new AtomicInteger();

    // "failures" is the number of calls that fail before the provider works.
    public SimulatedProvider(String name, String kind, int basePrice, long delayMillis, int failures,
                             Executor executor) {
        this.name = name;
        this.kind = kind;
        this.basePrice = basePrice;
        this.delayMillis = delayMillis;
        this.failures = failures;
        this.executor = executor;
    }

    @Override
    public String name() {
        return name;
    }

    public int calls() {
        return calls.get();
    }

    // The delayed executor needs no sleeping thread while waiting.
    @Override
    public CompletableFuture<List<Offer>> search(TripRequest request) {

        int call = calls.incrementAndGet();

        return CompletableFuture.supplyAsync(() -> {
            if (call <= failures) {
                throw new IllegalStateException("The server of " + name + " is not available.");
            }
            return createOffers(request);
        }, CompletableFuture.delayedExecutor(delayMillis, TimeUnit.MILLISECONDS, executor));
    }

    // The same request always has the same prices.
    private List<Offer> createOffers(TripRequest request) {
        Random random = new Random((name + request).hashCode());
        return List.of(offer(request, random, "Standard", 1.0), offer(request, random, "Comfort", 1.5));
    }

    private Offer offer(TripRequest request, Random random, String category, double factor) {

        // Hotels cost per night, transport costs once for the way there and back.
        int units = request.travelers() * (kind.equals("Hotel") ? request.nights() : 1);
        double price = basePrice * units * factor * (0.85 + random.nextDouble() * 0.3);
        return new Offer(name, kind, category, BigDecimal.valueOf(price).setScale(2, RoundingMode.HALF_UP));
    }
}
