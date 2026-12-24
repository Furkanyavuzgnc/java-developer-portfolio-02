// 146-LoadBalancerDemo.java
// Author: Furkan Yavuz Genç
// Description: Starts three servers and a proxy, stops one server under load
// and starts it again.

package demo;

import proxy.Backend;
import proxy.ProxyConfig;
import proxy.ReverseProxy;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LoadBalancerDemo {

    private static final int PORT = 8080;

    public static void main(String[] args) throws Exception {

        System.out.println("===== LOAD BALANCER DEMO =====");
        SampleServer slow = new SampleServer("C (slow)", 9003, 60);
        List<SampleServer> servers = List.of(new SampleServer("A", 9001, 10), new SampleServer("B", 9002, 10), slow);

        for (SampleServer server : servers) {
            server.start();
        }

        try {
            for (String strategy : List.of("round-robin", "least-connections", "client-hash")) {
                System.out.println("\nStrategy: " + strategy);
                try (ReverseProxy proxy = new ReverseProxy(config(strategy), _ -> {
                })) {
                    proxy.start();
                    System.out.println(sendRequests(400));
                }
            }

            System.out.println("\nStopping a server while requests are running:");
            try (ReverseProxy proxy = new ReverseProxy(config("round-robin"), text -> System.out.println("  " + text))) {
                proxy.start();
                Thread stopper = Thread.ofVirtual().start(() -> {
                    pause(100);
                    slow.stop();
                });
                System.out.println(sendRequests(1_000));
                stopper.join();
                slow.start();
                pause(1_000);
                System.out.println(sendRequests(300));
                System.out.println(proxy.statusText());
            }
        } finally {
            servers.forEach(SampleServer::stop);
        }
    }

    private static ProxyConfig config(String strategy) {
        List<Backend> backends = List.of(new Backend(URI.create("http://localhost:9001"), 1),
                new Backend(URI.create("http://localhost:9002"), 1), new Backend(URI.create("http://localhost:9003"), 1));
        return new ProxyConfig(PORT, strategy, backends, Duration.ofSeconds(5), "/health", Duration.ofMillis(200), 2, 2);
    }

    // 20 clients send requests at the same time.
    private static String sendRequests(int count) throws InterruptedException {

        Map<String, Integer> answers = new ConcurrentHashMap<>();
        long start = System.nanoTime();
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + PORT + "/")).build();

        try (HttpClient http = HttpClient.newHttpClient(); ExecutorService clients = Executors.newFixedThreadPool(20)) {
            for (int i = 0; i < count; i++) {
                clients.submit(() -> {
                    try {
                        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
                        String text = response.body().strip();
                        answers.merge(response.statusCode() == 200 ? text : "Error " + response.statusCode(), 1,
                                Integer::sum);
                    } catch (IOException e) {
                        answers.merge("Interrupted", 1, Integer::sum);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
        }

        return "  " + new TreeMap<>(answers) + " in " + (System.nanoTime() - start) / 1_000_000 + " ms";
    }

    private static void pause(int millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
