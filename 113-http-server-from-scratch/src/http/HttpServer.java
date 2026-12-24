// 113-HttpServer.java
// Author: Furkan Yavuz Genç
// Description: Accepts connections and handles each one in its own virtual
// thread.

package http;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.function.Consumer;

public final class HttpServer implements AutoCloseable {

    private static final int IDLE_MILLIS = 15_000;
    private static final int MAX_CONNECTIONS = 500;

    private final HttpHandler handler;
    private final Consumer<String> log;
    private final ServerSocket server = new ServerSocket();
    private final Set<Socket> connections = ConcurrentHashMap.newKeySet();
    private final Semaphore permits = new Semaphore(MAX_CONNECTIONS);
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public HttpServer(int port, HttpHandler handler, Consumer<String> log) throws IOException {

        this.handler = handler;
        this.log = log;

        // Only programs on this computer can connect.
        try {
            server.bind(new InetSocketAddress(InetAddress.getLoopbackAddress(), port));
        } catch (IOException e) {
            server.close();
            throw e;
        }
    }

    public void start() {
        Thread.ofPlatform().name("http-server").start(this::acceptAll);
    }

    public int port() {
        return server.getLocalPort();
    }

    private void acceptAll() {

        while (!server.isClosed()) {
            try {
                // Too many clients simply have to wait.
                permits.acquire();
                Socket socket = accept();
                connections.add(socket);
                executor.execute(() -> handleConnection(socket));
            } catch (InterruptedException e) {
                return;
            } catch (SocketException e) {
                // close() ends the waiting accept().
                permits.release();
            } catch (IOException e) {
                permits.release();
                log.accept("Connection problem: " + e.getMessage());
            }
        }
    }

    private Socket accept() throws IOException {
        Socket socket = server.accept();
        socket.setSoTimeout(IDLE_MILLIS);
        return socket;
    }

    private void handleConnection(Socket socket) {

        try (socket) {
            InputStream input = new BufferedInputStream(socket.getInputStream());
            OutputStream output = new BufferedOutputStream(socket.getOutputStream());
            RequestParser parser = new RequestParser(input);
            boolean keepAlive = true;

            while (keepAlive) {
                keepAlive = handleRequest(parser, output);
            }
        } catch (IOException e) {
            // The client went away or was silent for too long. This is normal.
        } finally {
            connections.remove(socket);
            permits.release();
        }
    }

    // Returns false when the connection should be closed.
    private boolean handleRequest(RequestParser parser, OutputStream output) throws IOException {

        HttpRequest request;

        try {
            request = parser.read();
        } catch (HttpException e) {
            // After an invalid request, nobody knows where the next one starts.
            try (HttpResponse response = HttpResponse.error(e.status())) {
                response.write(output, false, false);
            }
            log.accept("(invalid request) -> " + e.getMessage());
            return false;
        }

        if (request == null) {
            return false;
        }

        try (HttpResponse response = answer(request)) {
            response.write(output, request.method().equals("HEAD"), request.keepAlive());
            log.accept(request.method() + " " + printable(request.path()) + " -> " + response.status().code()
                    + ", " + response.length() + " bytes");
        }

        return request.keepAlive();
    }

    private HttpResponse answer(HttpRequest request) {
        try {
            return handler.handle(request);
        } catch (HttpException e) {
            HttpResponse response = HttpResponse.error(e.status());
            return e.status() == HttpStatus.METHOD_NOT_ALLOWED ? response.header("Allow", "GET, HEAD") : response;
        } catch (IOException | RuntimeException e) {
            // Details belong into the log and not into the browser.
            log.accept("Error: " + e);
            return HttpResponse.error(HttpStatus.SERVER_ERROR);
        }
    }

    // Control characters could fake additional lines in the log.
    private static String printable(String text) {
        return text.replaceAll("\\p{Cntrl}", "?");
    }

    @Override
    public void close() throws IOException {

        server.close();

        for (Socket socket : connections) {
            socket.close();
        }

        executor.close();
    }
}
