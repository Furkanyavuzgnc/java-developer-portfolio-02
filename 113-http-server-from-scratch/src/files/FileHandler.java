// 113-FileHandler.java
// Author: Furkan Yavuz Genç
// Description: Sends the files of one folder, with lists of folders, caching
// and partial downloads.

package files;

import http.HttpException;
import http.HttpHandler;
import http.HttpRequest;
import http.HttpResponse;
import http.HttpStatus;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class FileHandler implements HttpHandler {

    private static final Map<String, String> TYPES = Map.ofEntries(
            Map.entry("html", "text/html; charset=utf-8"),
            Map.entry("css", "text/css; charset=utf-8"),
            Map.entry("js", "text/javascript; charset=utf-8"),
            Map.entry("txt", "text/plain; charset=utf-8"),
            Map.entry("json", "application/json"),
            Map.entry("png", "image/png"),
            Map.entry("jpg", "image/jpeg"),
            Map.entry("gif", "image/gif"),
            Map.entry("svg", "image/svg+xml"),
            Map.entry("pdf", "application/pdf"),
            Map.entry("mp4", "video/mp4"));

    private static final Pattern RANGE = Pattern.compile("bytes=(\\d{0,18})-(\\d{0,18})");

    private final Path root;

    public FileHandler(Path root) throws IOException {
        // The real path resolves links. It is needed for the check below.
        this.root = root.toRealPath();
    }

    @Override
    public HttpResponse handle(HttpRequest request) throws IOException, HttpException {

        if (!request.method().equals("GET") && !request.method().equals("HEAD")) {
            throw new HttpException(HttpStatus.METHOD_NOT_ALLOWED);
        }

        Path file = resolve(request.path());

        if (Files.isDirectory(file)) {

            // Without the slash, relative links in the page would be wrong.
            if (!request.path().endsWith("/")) {
                return HttpResponse.empty(HttpStatus.MOVED_PERMANENTLY)
                        .header("Location", encode(root.relativize(file)) + "/");
            }

            Path index = file.resolve("index.html");

            if (!Files.isRegularFile(index)) {
                return listFolder(file);
            }

            file = index;
        }

        return sendFile(file, request);
    }

    // A path such as /../../secret.txt must never leave the folder. Links are
    // resolved first, because they could also point to the outside.
    private Path resolve(String path) throws HttpException {
        try {
            Path file = root.resolve(path.substring(1).replace('\\', '/').replaceFirst("^/+", "")).toRealPath();
            if (file.startsWith(root)) {
                return file;
            }
        } catch (IOException | InvalidPathException e) {
            // Does not exist or is not a valid name.
        }
        throw new HttpException(HttpStatus.NOT_FOUND);
    }

    private HttpResponse sendFile(Path file, HttpRequest request) throws IOException, HttpException {

        long size = Files.size(file);
        String tag = "\"" + Long.toHexString(Files.getLastModifiedTime(file).toMillis()) + "-"
                + Long.toHexString(size) + "\"";

        // The browser already has this version of the file.
        if (tag.equals(request.header("if-none-match"))) {
            return HttpResponse.empty(HttpStatus.NOT_MODIFIED).header("ETag", tag);
        }

        long start = 0;
        long end = size - 1;
        boolean partial = false;
        String range = request.header("range");
        String ifRange = request.header("if-range");

        if (range != null && (ifRange == null || ifRange.equals(tag))) {

            Matcher matcher = RANGE.matcher(range);

            // An unknown format is ignored, and the complete file is sent.
            if (matcher.matches() && !range.equals("bytes=-")) {
                partial = true;
                String first = matcher.group(1);
                String last = matcher.group(2);

                if (first.isEmpty()) {
                    // "bytes=-500" means the last 500 bytes.
                    start = Long.parseLong(last) == 0 ? size : Math.max(0, size - Long.parseLong(last));
                } else {
                    start = Long.parseLong(first);
                    end = last.isEmpty() ? end : Math.min(end, Long.parseLong(last));
                }
                if (start >= size || start > end) {
                    return HttpResponse.error(HttpStatus.RANGE_NOT_SATISFIABLE)
                            .header("Content-Range", "bytes */" + size);
                }
            }
        }

        InputStream input = Files.newInputStream(file);

        try {
            input.skipNBytes(start);
        } catch (IOException e) {
            input.close();
            throw e;
        }

        HttpResponse response = new HttpResponse(partial ? HttpStatus.PARTIAL_CONTENT : HttpStatus.OK,
                type(file), input, end - start + 1)
                .header("ETag", tag)
                .header("Accept-Ranges", "bytes")
                .header("Cache-Control", "no-cache")
                .header("X-Content-Type-Options", "nosniff");

        return partial ? response.header("Content-Range", "bytes " + start + "-" + end + "/" + size) : response;
    }

    private static String type(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        return TYPES.getOrDefault(name.substring(name.lastIndexOf('.') + 1), "application/octet-stream");
    }

    private HttpResponse listFolder(Path folder) throws IOException {

        List<Path> files;

        try (Stream<Path> stream = Files.list(folder)) {
            files = stream.sorted(Comparator.comparing((Path file) -> !Files.isDirectory(file))
                    .thenComparing(file -> file.getFileName().toString())).toList();
        }

        String title = escape("/" + root.relativize(folder).toString().replace('\\', '/'));
        StringBuilder page = new StringBuilder("<!DOCTYPE html><meta charset=\"utf-8\"><title>" + title
                + "</title>\n<h1>" + title + "</h1>\n<ul>\n");

        if (!folder.equals(root)) {
            page.append("<li><a href=\"../\">../</a></li>\n");
        }

        for (Path file : files) {
            String slash = Files.isDirectory(file) ? "/" : "";
            page.append("<li><a href=\"").append(encode(root.relativize(file))).append(slash).append("\">")
                    .append(escape(file.getFileName().toString())).append(slash).append("</a></li>\n");
        }

        return HttpResponse.text(HttpStatus.OK, "text/html", page.append("</ul>\n").toString());
    }

    // Encode every part of the path, but keep the slashes between them.
    private static String encode(Path relative) {
        return Stream.of(relative.toString().split("[\\\\/]"))
                .map(part -> URLEncoder.encode(part, StandardCharsets.UTF_8).replace("+", "%20"))
                .collect(Collectors.joining("/", "/", ""));
    }

    // A file name could contain HTML and would otherwise become part of the page.
    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
