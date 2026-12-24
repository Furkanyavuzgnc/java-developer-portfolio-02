// 113-RequestParser.java
// Author: Furkan Yavuz Genç
// Description: Reads requests from the bytes of a connection.

package http;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class RequestParser {

    // Without limits, a client could fill the memory of the server.
    private static final int MAX_REQUEST_LINE = 8 * 1024;
    private static final int MAX_HEADERS = 32 * 1024;
    private static final int MAX_BODY = 1024 * 1024;

    private static final String TOKEN = "[A-Za-z0-9!#$%&'*+.^_`|~-]+";

    private final InputStream input;

    RequestParser(InputStream input) {
        this.input = input;
    }

    // Returns null when the client has closed the connection.
    HttpRequest read() throws IOException, HttpException {

        String line = readLine(MAX_REQUEST_LINE, HttpStatus.URI_TOO_LONG);

        // Some clients send an empty line after the previous request.
        if (line != null && line.isEmpty()) {
            line = readLine(MAX_REQUEST_LINE, HttpStatus.URI_TOO_LONG);
        }
        if (line == null) {
            return null;
        }

        String[] parts = line.split(" ", -1);

        if (parts.length != 3 || !parts[0].matches(TOKEN) || !parts[2].matches("HTTP/\\d\\.\\d")) {
            throw new HttpException(HttpStatus.BAD_REQUEST);
        }
        if (!parts[2].startsWith("HTTP/1.")) {
            throw new HttpException(HttpStatus.VERSION_NOT_SUPPORTED);
        }

        Map<String, String> headers = readHeaders();

        if (parts[2].equals("HTTP/1.1") && !headers.containsKey("host")) {
            throw new HttpException(HttpStatus.BAD_REQUEST);
        }

        return new HttpRequest(parts[0], decodePath(parts[1]), parts[2], headers, readBody(headers));
    }

    private Map<String, String> readHeaders() throws IOException, HttpException {

        Map<String, String> headers = new HashMap<>();
        int remaining = MAX_HEADERS;

        while (true) {

            String line = readLine(remaining, HttpStatus.HEADERS_TOO_LARGE);

            if (line == null) {
                throw new EOFException();
            }
            if (line.isEmpty()) {
                return headers;
            }

            // Empty headers also count, otherwise there could be millions.
            remaining -= line.length() + 2;
            int colon = line.indexOf(':');

            if (colon < 1 || !line.substring(0, colon).matches(TOKEN)) {
                throw new HttpException(HttpStatus.BAD_REQUEST);
            }

            String name = line.substring(0, colon).toLowerCase(Locale.ROOT);
            String value = line.substring(colon + 1).strip();

            // Two different lengths are a known trick to smuggle a second
            // request past a proxy.
            if (headers.containsKey(name) && (name.equals("content-length") || name.equals("host"))) {
                throw new HttpException(HttpStatus.BAD_REQUEST);
            }

            headers.merge(name, value, (first, second) -> first + ", " + second);
        }
    }

    private byte[] readBody(Map<String, String> headers) throws IOException, HttpException {

        if (headers.containsKey("transfer-encoding")) {
            throw new HttpException(HttpStatus.NOT_IMPLEMENTED);
        }

        String length = headers.get("content-length");

        if (length == null) {
            return new byte[0];
        }
        if (!length.matches("\\d{1,18}")) {
            throw new HttpException(HttpStatus.BAD_REQUEST);
        }
        if (Long.parseLong(length) > MAX_BODY) {
            throw new HttpException(HttpStatus.CONTENT_TOO_LARGE);
        }

        byte[] body = input.readNBytes(Integer.parseInt(length));

        if (body.length < Integer.parseInt(length)) {
            throw new EOFException();
        }

        return body;
    }

    // Read until the line break. Returns null at the end of the stream.
    private String readLine(int limit, HttpStatus tooLong) throws IOException, HttpException {

        ByteArrayOutputStream line = new ByteArrayOutputStream();
        int next;

        while ((next = input.read()) != '\n') {
            if (next < 0) {
                if (line.size() == 0) {
                    return null;
                }
                throw new EOFException();
            }
            if (line.size() >= limit) {
                throw new HttpException(tooLong);
            }
            line.write(next);
        }

        String text = line.toString(StandardCharsets.ISO_8859_1);
        return text.endsWith("\r") ? text.substring(0, text.length() - 1) : text;
    }

    // "/my%20file?x=1" -> "/my file"
    private static String decodePath(String target) throws HttpException {

        String path = target.split("[?#]", 2)[0];

        if (!path.startsWith("/")) {
            throw new HttpException(HttpStatus.BAD_REQUEST);
        }

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        for (int i = 0; i < path.length(); i++) {
            char c = path.charAt(i);
            if (c == '%') {
                int high = i + 2 < path.length() ? hexDigit(path.charAt(i + 1)) : -1;
                int low = i + 2 < path.length() ? hexDigit(path.charAt(i + 2)) : -1;
                if (high < 0 || low < 0) {
                    throw new HttpException(HttpStatus.BAD_REQUEST);
                }
                bytes.write(high * 16 + low);
                i += 2;
            } else {
                bytes.write(c);
            }
        }

        try {
            // A new decoder reports invalid bytes instead of replacing them.
            return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes.toByteArray())).toString();
        } catch (CharacterCodingException e) {
            throw new HttpException(HttpStatus.BAD_REQUEST);
        }
    }

    private static int hexDigit(char c) {
        return c < 128 ? Character.digit(c, 16) : -1;
    }
}
