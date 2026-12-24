// 146-ReverseProxy.java
// Author: Furkan Yavuz Genç
// Description: Receives requests and forwards them to one of the servers.

package proxy;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public final class ReverseProxy implements AutoCloseable {

    private static final String STATUS_PATH = "/_proxy/status";

    // They belong to one connection and must not be forwarded.
    private static final Set<String> CONNECTION_HEADERS = Set.of("connection", "keep-alive", "proxy-authenticate",
            "proxy-authorization", "proxy-connection", "te", "trailer", "transfer-encoding", "upgrade");

    // Set by the HTTP client itself, or replaced by our own values
    private static final Set<String> REPLACED_HEADERS = Set.of("host", "content-length", "expect", "x-forwarded-for",
            "x-forwarded-host", "x-forwarded-proto", "forwarded");

    // Reading twice does no harm, but ordering something twice does.
    private static final Set<String> REPEATABLE_METHODS = Set.of("GET", "HEAD", "OPTIONS");

    private final ProxyConfig config;
    private final LoadBalancer balancer;
    private final HttpServer server;
    private final HttpClient http;
    private final HealthChecker health;
    private final ExecutorService threads = Executors.newVirtualThreadPerTaskExecutor();

    public ReverseProxy(ProxyConfig config, Consumer<String> log) throws IOException {
        this.config = config;
        this.balancer = new LoadBalancer(config.backends(), Strategy.of(config.strategy()));
        this.http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                .followRedirects(HttpClient.Redirect.NEVER).connectTimeout(Duration.ofSeconds(2)).build();
        this.health = new HealthChecker(http, config.backends(), config, log);
        this.server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), config.port()), 0);
        server.setExecutor(threads);
        server.createContext("/", this::handle);
        server.createContext(STATUS_PATH, this::showStatus);
    }

    public void start() {
        health.start();
        server.start();
    }

    public int port() {
        return server.getAddress().getPort();
    }

    // ----- Forwarding -----

    private void handle(HttpExchange exchange) throws IOException {

        String client = exchange.getRemoteAddress().getAddress().getHostAddress();
        Set<Backend> tried = new HashSet<>();
        Body body = new Body(exchange);

        while (true) {

            Optional<Backend> chosen = balancer.acquire(client, tried);

            if (chosen.isEmpty()) {
                exchange.getResponseHeaders().set("Retry-After", "5");
                answer(exchange, tried.isEmpty() ? 503 : 502, "No server is available at the moment.");
                return;
            }

            Backend backend = chosen.get();

            try {
                HttpResponse<InputStream> response = http.send(createRequest(exchange, backend, client, body),
                        HttpResponse.BodyHandlers.ofInputStream());
                sendBack(exchange, response, backend);
                return;
            } catch (HttpTimeoutException e) {
                if (!(e.getCause() instanceof ConnectException)) {
                    // The server is perhaps still working on it.
                    failed(backend, e);
                    answer(exchange, 504, "The server did not answer in time.");
                    return;
                }
                failed(backend, e);
            } catch (IllegalArgumentException e) {
                answer(exchange, 400, "This request is not supported.");
                return;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                answer(exchange, 503, "The proxy is stopping.");
                return;
            } catch (ResponseInterruptedException e) {
                // A part of the answer is already sent, so another server
                // cannot help. An exception closes the connection. This is the
                // only way to tell the client that something is missing.
                throw e;
            } catch (IOException e) {
                if (body.interrupted()) {
                    // The client is gone. This is not the fault of the server.
                    throw e;
                }
                failed(backend, e);
                boolean neverArrived = e instanceof ConnectException;
                if (body.used() || !neverArrived && !REPEATABLE_METHODS.contains(exchange.getRequestMethod())) {
                    answer(exchange, 502, "The server has closed the connection.");
                    return;
                }
            } finally {
                backend.finished();
            }

            tried.add(backend);
        }
    }

    private void failed(Backend backend, IOException e) {
        backend.requestFailed();
        health.failed(backend, e.getClass().getSimpleName());
    }

    // The body is not stored in memory but passed on directly. So it can be
    // used only once.
    private static final class Body {

        private final HttpExchange exchange;
        private final AtomicBoolean used = new AtomicBoolean();
        private final AtomicBoolean interrupted = new AtomicBoolean();

        private Body(HttpExchange exchange) {
            this.exchange = exchange;
        }

        private boolean used() {
            return used.get();
        }

        private boolean interrupted() {
            return interrupted.get();
        }

        private BodyPublisher publisher() {

            String length = exchange.getRequestHeaders().getFirst("Content-Length");
            boolean chunked = exchange.getRequestHeaders().containsKey("Transfer-Encoding");

            if (!chunked && (length == null || length.equals("0"))) {
                return BodyPublishers.noBody();
            }

            BodyPublisher stream = BodyPublishers.ofInputStream(() -> {
                used.set(true);
                return new FilterInputStream(exchange.getRequestBody()) {
                    @Override
                    public int read(byte[] buffer, int offset, int count) throws IOException {
                        try {
                            return super.read(buffer, offset, count);
                        } catch (IOException e) {
                            interrupted.set(true);
                            throw e;
                        }
                    }
                };
            });

            return chunked ? stream : BodyPublishers.fromPublisher(stream, Long.parseLong(length));
        }
    }

    private HttpRequest createRequest(HttpExchange exchange, Backend backend, String client, Body body) {

        URI uri = exchange.getRequestURI();
        String path = uri.getRawPath() + (uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery());

        if (!path.startsWith("/")) {
            throw new IllegalArgumentException(path);
        }

        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(backend.address() + path))
                .timeout(config.timeout()).method(exchange.getRequestMethod(), body.publisher());

        Headers headers = exchange.getRequestHeaders();
        Set<String> forbidden = connectionHeaders(headers.getOrDefault("Connection", List.of()));

        headers.forEach((name, values) -> {
            String lower = name.toLowerCase(Locale.ROOT);
            if (!forbidden.contains(lower) && !REPLACED_HEADERS.contains(lower)) {
                values.forEach(value -> request.header(name, value));
            }
        });

        // Without them, the server would think that all requests come from the
        // proxy. Values sent by the client are not used: they could be wrong.
        request.header("X-Forwarded-For", client);
        request.header("X-Forwarded-Proto", "http");
        String host = headers.getFirst("Host");
        if (host != null) {
            request.header("X-Forwarded-Host", host);
        }

        return request.build();
    }

    // "Connection: close, X-Test" says that X-Test is also only for this
    // connection.
    private static Set<String> connectionHeaders(List<String> connection) {
        Set<String> result = new HashSet<>(CONNECTION_HEADERS);
        for (String value : connection) {
            for (String name : value.split(",")) {
                result.add(name.strip().toLowerCase(Locale.ROOT));
            }
        }
        return result;
    }

    private static final class ResponseInterruptedException extends IOException {
        private ResponseInterruptedException(IOException cause) {
            super(cause);
        }
    }

    private void sendBack(HttpExchange exchange, HttpResponse<InputStream> response, Backend backend)
            throws IOException {

        try (InputStream input = response.body()) {

            Set<String> forbidden = connectionHeaders(response.headers().allValues("Connection"));
            boolean head = exchange.getRequestMethod().equals("HEAD");

            response.headers().map().forEach((name, values) -> {
                String lower = name.toLowerCase(Locale.ROOT);
                // For HEAD, the length describes a body that is not sent.
                if (!forbidden.contains(lower) && (head || !lower.equals("content-length"))) {
                    values.forEach(value -> exchange.getResponseHeaders().add(name, value));
                }
            });

            int status = response.statusCode();
            long length = response.headers().firstValueAsLong("Content-Length").orElse(-1);
            boolean empty = head || status == 204 || status == 304 || length == 0;

            // For this class, -1 means no body and 0 means unknown length.
            exchange.sendResponseHeaders(status, empty ? -1 : length > 0 ? length : 0);

            if (!empty) {
                copy(input, exchange, backend);
            }
        } catch (ResponseInterruptedException e) {
            throw e;
        } catch (IOException e) {
            throw new ResponseInterruptedException(e);
        }

        exchange.close();
    }

    // Every part is passed on immediately. Otherwise, live streams would not
    // work.
    private void copy(InputStream input, HttpExchange exchange, Backend backend) throws IOException {

        OutputStream output = exchange.getResponseBody();
        byte[] buffer = new byte[16_384];

        while (true) {
            int count;
            try {
                count = input.read(buffer);
            } catch (IOException e) {
                failed(backend, e);
                throw new ResponseInterruptedException(e);
            }
            if (count < 0) {
                break;
            }
            // An error here is the fault of the client, not of the server.
            output.write(buffer, 0, count);
            output.flush();
        }
    }

    private static void answer(HttpExchange exchange, int status, String text) throws IOException {
        byte[] bytes = (text + "\n").getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        boolean head = exchange.getRequestMethod().equals("HEAD");
        exchange.sendResponseHeaders(status, head ? -1 : bytes.length);
        if (!head) {
            exchange.getResponseBody().write(bytes);
        }
        exchange.close();
    }

    // ----- Status -----

    private void showStatus(HttpExchange exchange) throws IOException {
        answer(exchange, 200, statusText());
    }

    public String statusText() {
        StringBuilder text = new StringBuilder("Strategy: " + config.strategy() + "\n");
        text.append(String.format(Locale.ROOT, "%-28s %-10s %6s %6s %8s %6s", "Server", "State", "Weight", "Active",
                "Requests", "Errors"));
        for (Backend backend : balancer.backends()) {
            text.append(String.format(Locale.ROOT, "%n%-28s %-10s %6d %6d %8d %6d", backend,
                    backend.isHealthy() ? "healthy" : "UNHEALTHY", backend.weight(), backend.active(),
                    backend.requests(), backend.errors()));
        }
        return text.toString();
    }

    // Running requests get up to 5 seconds to finish.
    @Override
    public void close() {
        health.close();
        server.stop(5);
        threads.shutdownNow();
        http.shutdownNow();
    }
}
