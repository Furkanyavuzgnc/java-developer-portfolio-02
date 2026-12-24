// 113-HttpResponse.java
// Author: Furkan Yavuz Genç
// Description: A response. The body is a stream, so that large files do not
// have to fit into memory.

package http;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

public final class HttpResponse implements AutoCloseable {

    private final HttpStatus status;
    private final InputStream body;
    private final long length;
    private final Map<String, String> headers = new LinkedHashMap<>();

    public HttpResponse(HttpStatus status, String contentType, InputStream body, long length) {
        this.status = status;
        this.body = body;
        this.length = length;
        if (contentType != null) {
            header("Content-Type", contentType);
        }
    }

    public static HttpResponse text(HttpStatus status, String contentType, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        return new HttpResponse(status, contentType + "; charset=utf-8", new ByteArrayInputStream(bytes),
                bytes.length);
    }

    public static HttpResponse error(HttpStatus status) {
        String title = status.code() + " " + status.text();
        return text(status, "text/html", "<!DOCTYPE html><title>" + title + "</title><h1>" + title + "</h1>\n");
    }

    public static HttpResponse empty(HttpStatus status) {
        return new HttpResponse(status, null, InputStream.nullInputStream(), 0);
    }

    public HttpResponse header(String name, String value) {
        // A line break in a value would allow to add foreign headers.
        if (value.indexOf('\r') >= 0 || value.indexOf('\n') >= 0) {
            throw new IllegalArgumentException("Line breaks are not allowed in headers.");
        }
        headers.put(name, value);
        return this;
    }

    public HttpStatus status() {
        return status;
    }

    public long length() {
        return length;
    }

    void write(OutputStream output, boolean headOnly, boolean keepAlive) throws IOException {

        StringBuilder head = new StringBuilder("HTTP/1.1 " + status.code() + " " + status.text() + "\r\n");
        head.append("Date: ").append(DateTimeFormatter.RFC_1123_DATE_TIME
                .format(ZonedDateTime.now(ZoneOffset.UTC))).append("\r\n");
        head.append("Connection: ").append(keepAlive ? "keep-alive" : "close").append("\r\n");

        // 304 has no body by definition.
        if (status != HttpStatus.NOT_MODIFIED) {
            head.append("Content-Length: ").append(length).append("\r\n");
        }

        headers.forEach((name, value) -> head.append(name).append(": ").append(value).append("\r\n"));
        output.write(head.append("\r\n").toString().getBytes(StandardCharsets.ISO_8859_1));

        if (!headOnly) {
            copyBody(output);
        }

        output.flush();
    }

    private void copyBody(OutputStream output) throws IOException {

        byte[] buffer = new byte[16 * 1024];
        long remaining = length;

        while (remaining > 0) {
            int count = body.read(buffer, 0, (int) Math.min(buffer.length, remaining));
            if (count < 0) {
                // The file became shorter. The promised length is now wrong,
                // so the connection must not be used anymore.
                throw new IOException("The body ended too early.");
            }
            output.write(buffer, 0, count);
            remaining -= count;
        }
    }

    @Override
    public void close() throws IOException {
        body.close();
    }
}
