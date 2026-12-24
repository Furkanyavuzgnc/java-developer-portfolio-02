// 137-HttpRequest.java
// Author: Furkan Yavuz Genç
// Description: The head of an HTTP request. Every WebSocket connection
// starts as a normal request.

package websocket;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public record HttpRequest(String method, String path, Map<String, String> headers) {

    // This text is part of the standard (RFC 6455). It proves that the server
    // really knows WebSockets.
    private static final String MAGIC = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";

    // Returns null if the text is not a valid request.
    public static HttpRequest parse(String head) {

        String[] lines = head.split("\r\n");
        String[] first = lines[0].split(" ");

        if (first.length != 3 || !first[2].startsWith("HTTP/1.")) {
            return null;
        }

        Map<String, String> headers = new HashMap<>();

        for (int i = 1; i < lines.length; i++) {
            int colon = lines[i].indexOf(':');
            if (colon <= 0) {
                return null;
            }
            headers.put(lines[i].substring(0, colon).toLowerCase(Locale.ROOT), lines[i].substring(colon + 1).strip());
        }

        return new HttpRequest(first[0], first[1].split("\\?", 2)[0], headers);
    }

    public String header(String name) {
        return headers.getOrDefault(name, "");
    }

    public boolean isWebSocket() {
        return method.equals("GET") && header("upgrade").equalsIgnoreCase("websocket")
                && header("connection").toLowerCase(Locale.ROOT).contains("upgrade")
                && header("sec-websocket-version").equals("13") && !header("sec-websocket-key").isEmpty();
    }

    // Browsers allow every page on the internet to connect to localhost. The
    // origin tells which page it was, so foreign pages can be refused.
    public boolean isSameOrigin() {
        String origin = header("origin");
        return origin.isEmpty() || origin.equals("http://" + header("host"));
    }

    public String acceptKey() {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-1")
                    .digest((header("sec-websocket-key") + MAGIC).getBytes(StandardCharsets.ISO_8859_1));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
