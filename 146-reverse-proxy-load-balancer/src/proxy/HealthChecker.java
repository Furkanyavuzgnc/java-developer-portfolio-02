// 146-HealthChecker.java
// Author: Furkan Yavuz Genç
// Description: Asks all servers regularly if they are alive.

package proxy;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/*
 * Two ways to notice a broken server:
 *   - active: this class sends a request to /health
 *   - passive: a normal request could not be sent (see failed)
 * The way back is only possible with active checks, because an unhealthy server
 * gets no normal requests.
 */
final class HealthChecker implements AutoCloseable {

    private final HttpClient http;
    private final List<Backend> backends;
    private final ProxyConfig config;
    private final Consumer<String> log;
    private final ScheduledExecutorService timer = Executors.newScheduledThreadPool(0, Thread.ofVirtual().factory());

    HealthChecker(HttpClient http, List<Backend> backends, ProxyConfig config, Consumer<String> log) {
        this.http = http;
        this.backends = backends;
        this.config = config;
        this.log = log;
    }

    // Every server has its own task, so a slow one does not delay the others.
    void start() {
        long interval = config.healthInterval().toMillis();
        for (Backend backend : backends) {
            timer.scheduleWithFixedDelay(() -> check(backend), 0, interval, TimeUnit.MILLISECONDS);
        }
    }

    private void check(Backend backend) {

        HttpRequest request = HttpRequest.newBuilder(backend.address().resolve(config.healthPath()))
                .timeout(Duration.ofMillis(Math.max(500, config.healthInterval().toMillis()))).build();

        try {
            int status = http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status >= 200 && status < 300) {
                if (backend.success(config.successesUntilHealthy())) {
                    log.accept(backend + " is healthy again");
                }
            } else {
                failed(backend, "status " + status);
            }
        } catch (IOException e) {
            failed(backend, e.getClass().getSimpleName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    void failed(Backend backend, String reason) {
        if (backend.failure(config.failuresUntilUnhealthy())) {
            log.accept(backend + " is unhealthy: " + reason);
        }
    }

    @Override
    public void close() {
        timer.shutdownNow();
    }
}
