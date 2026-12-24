// 113-HttpRequest.java
// Author: Furkan Yavuz Genç
// Description: A parsed request. Header names are stored in lower case,
// because their case does not matter.

package http;

import java.util.Map;

public record HttpRequest(String method, String path, String version, Map<String, String> headers, byte[] body) {

    public String header(String name) {
        return headers.get(name);
    }

    // HTTP/1.1 keeps connections open unless the client wants to close them.
    public boolean keepAlive() {
        String connection = headers.getOrDefault("connection", "");
        return version.equals("HTTP/1.1") ? !connection.equalsIgnoreCase("close")
                : connection.equalsIgnoreCase("keep-alive");
    }
}
