// 080-AppConfig.java
// Author: Furkan Yavuz Genç
// Description: The typed configuration of an imaginary web application.

package settings;

import ini.Default;

import java.time.Duration;
import java.util.List;

public record AppConfig(Server server, Database database, Logging logging) {

    public enum Level {
        DEBUG, INFO, WARNING, ERROR
    }

    public record Server(String host, int port,
                         @Default("30s") Duration timeout,
                         @Default("") List<String> allowedOrigins) {

        public Server {
            if (port < 1 || port > 65535) {
                throw new IllegalArgumentException("the port must be between 1 and 65535");
            }
        }
    }

    public record Database(String url, @Default("10") int maxConnections, @Default("no") boolean readOnly) {
    }

    public record Logging(@Default("info") Level level, @Default("1.0") double sampleRate,
                          @Default("app.log") String file) {
    }
}
