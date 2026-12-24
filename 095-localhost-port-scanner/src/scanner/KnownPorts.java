// 095-KnownPorts.java
// Author: Furkan Yavuz Genç
// Description: The usual services of well-known ports. This is only a guess,
// any program can use any port.

package scanner;

import java.util.Map;

final class KnownPorts {

    private static final Map<Integer, String> NAMES = Map.ofEntries(
            Map.entry(21, "FTP"), Map.entry(22, "SSH"), Map.entry(25, "SMTP"), Map.entry(53, "DNS"),
            Map.entry(80, "HTTP"), Map.entry(110, "POP3"), Map.entry(135, "Windows RPC"),
            Map.entry(139, "NetBIOS"), Map.entry(143, "IMAP"), Map.entry(443, "HTTPS"),
            Map.entry(445, "Windows file sharing"), Map.entry(1433, "SQL Server"),
            Map.entry(3000, "Development server"), Map.entry(3306, "MySQL"), Map.entry(3389, "Remote Desktop"),
            Map.entry(5432, "PostgreSQL"), Map.entry(6379, "Redis"), Map.entry(8080, "HTTP (alternative)"),
            Map.entry(8443, "HTTPS (alternative)"), Map.entry(9200, "Elasticsearch"),
            Map.entry(27017, "MongoDB"));

    private KnownPorts() {
    }

    static String nameOf(int port) {
        return NAMES.getOrDefault(port, "unknown");
    }
}
