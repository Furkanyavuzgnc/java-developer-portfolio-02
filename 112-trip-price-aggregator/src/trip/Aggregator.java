// 112-Aggregator.java
// Author: Furkan Yavuz Genç
// Description: Asks all providers at the same time and combines their
// answers.

package trip;

import trip.ProviderResult.Failure;
import trip.ProviderResult.Success;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class Aggregator {

    // All results of a search and the time it took.
    public record Report(List<ProviderResult> results, long millis) {

        public List<Offer> offers(String kind) {
            return results.stream()
                    .filter(Success.class::isInstance)
                    .flatMap(result -> ((Success) result).offers().stream())
                    .filter(offer -> offer.kind().equals(kind))
                    .sorted(Comparator.comparing(Offer::price))
                    .toList();
        }
    }

    private final List<Provider> providers;
    private final Duration timeout;
    private final int maxRetries;

    public Aggregator(List<Provider> providers, Duration timeout, int maxRetries) {
        this.providers = List.copyOf(providers);
        this.timeout = timeout;
        this.maxRetries = maxRetries;
    }

    // The listener is informed as soon as a single provider is ready.
    public CompletableFuture<Report> search(TripRequest request, Consumer<ProviderResult> listener) {

        long start = System.nanoTime();
        List<CompletableFuture<ProviderResult>> futures = new ArrayList<>();

        // Start everything first. Waiting inside this loop would make the
        // providers run one after another.
        for (Provider provider : providers) {
            // The listener is part of the chain. The search is therefore not
            // finished before every result was reported.
            futures.add(ask(provider, request).thenApply(result -> {
                listener.accept(result);
                return result;
            }));
        }

        // ask() never fails, so allOf() always waits for all of them.
        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new))
                .thenApply(_ -> new Report(futures.stream().map(CompletableFuture::join).toList(),
                        millisSince(start)));
    }

    private CompletableFuture<ProviderResult> ask(Provider provider, TripRequest request) {

        long start = System.nanoTime();

        // One time limit for all attempts together.
        return withRetries(() -> provider.search(request), maxRetries)
                .orTimeout(timeout.toMillis(), TimeUnit.MILLISECONDS)
                .handle((offers, error) -> error == null
                        ? new Success(provider.name(), millisSince(start), offers)
                        : new Failure(provider.name(), millisSince(start), reason(error)));
    }

    private static <T> CompletableFuture<T> withRetries(Supplier<CompletableFuture<T>> action, int retries) {

        CompletableFuture<T> attempt;

        try {
            attempt = action.get();
        } catch (RuntimeException e) {
            // Also a provider that fails before returning a future is handled.
            attempt = CompletableFuture.failedFuture(e);
        }

        return retries == 0 ? attempt
                : attempt.exceptionallyCompose(_ -> withRetries(action, retries - 1));
    }

    // Futures often wrap the original exception.
    private String reason(Throwable error) {

        Throwable cause = error;

        while (cause instanceof CompletionException && cause.getCause() != null) {
            cause = cause.getCause();
        }

        return cause instanceof TimeoutException
                ? "No answer within " + timeout.toMillis() + " ms." : String.valueOf(cause.getMessage());
    }

    private static long millisSince(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }
}
