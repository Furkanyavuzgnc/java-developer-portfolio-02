// 146-SampleServer.java
// Author: Furkan Yavuz Genç
// Description: A small server for trying the proxy. It can be stopped and
// started again.

package demo;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class SampleServer {

    private final String name;
    private final int port;
    private final int delayMillis;
    private HttpServer server;
    private ExecutorService threads;

    SampleServer(String name, int port, int delayMillis) {
        this.name = name;
        this.port = port;
        this.delayMillis = delayMillis;
    }

    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        threads = Executors.newVirtualThreadPerTaskExecutor();
        server.setExecutor(threads);
        server.createContext("/", exchange -> {
            try {
                Thread.sleep(exchange.getRequestURI().getPath().equals("/health") ? 0 : delayMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            byte[] text = ("Hello from " + name + "\n").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, text.length);
            exchange.getResponseBody().write(text);
            exchange.close();
        });
        server.start();
    }

    // Like a crash: running requests are interrupted.
    void stop() {
        server.stop(0);
        threads.shutdownNow();
    }
}
