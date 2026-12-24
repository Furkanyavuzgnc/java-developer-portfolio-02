// 146-ProxyConfig.java
// Author: Furkan Yavuz Genç
// Description: The settings of the proxy.

package proxy;

import java.io.IOException;
import java.io.Reader;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public record ProxyConfig(int port, String strategy, List<Backend> backends, Duration timeout, String healthPath,
                          Duration healthInterval, int failuresUntilUnhealthy, int successesUntilHealthy) {

    public ProxyConfig {
        if (backends.isEmpty()) {
            throw new IllegalArgumentException("At least one server is necessary.");
        }
        if (!healthPath.startsWith("/")) {
            throw new IllegalArgumentException("health.path must start with a slash.");
        }
    }

    public static ProxyConfig load(Path file) throws IOException {

        Properties properties = new Properties();

        try (Reader reader = Files.newBufferedReader(file)) {
            properties.load(reader);
        }

        List<Backend> backends = new ArrayList<>();

        // "http://localhost:9001*2" means weight 2.
        for (String text : properties.getProperty("servers", "").split(",")) {
            if (!text.isBlank()) {
                String[] parts = text.strip().split("\\*", 2);
                URI address = URI.create(parts[0].strip());
                boolean http = "http".equals(address.getScheme()) || "https".equals(address.getScheme());
                if (!http || address.getHost() == null || !address.getRawPath().isEmpty()) {
                    throw new IllegalArgumentException("Not a valid server: " + parts[0]);
                }
                backends.add(new Backend(address, parts.length == 2 ? positive("weight", parts[1].strip()) : 1));
            }
        }

        return new ProxyConfig(positive("port", properties.getProperty("port", "8080")),
                properties.getProperty("strategy", "round-robin").strip(), backends,
                Duration.ofMillis(positive("timeout.ms", properties.getProperty("timeout.ms", "10000"))),
                properties.getProperty("health.path", "/health").strip(),
                Duration.ofMillis(positive("health.interval.ms", properties.getProperty("health.interval.ms", "2000"))),
                positive("health.failures", properties.getProperty("health.failures", "2")),
                positive("health.successes", properties.getProperty("health.successes", "2")));
    }

    private static int positive(String name, String text) {
        if (!text.strip().matches("[1-9]\\d{0,8}")) {
            throw new IllegalArgumentException(name + " must be a positive number, but is: " + text);
        }
        return Integer.parseInt(text.strip());
    }
}
