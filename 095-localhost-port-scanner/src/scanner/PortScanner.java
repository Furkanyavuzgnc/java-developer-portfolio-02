// 095-PortScanner.java
// Author: Furkan Yavuz Genç
// Description: Checks the ports of this computer. The address is fixed, so
// no other computer can be scanned.

package scanner;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;

public class PortScanner {

    public static final int MAX_PORT = 65_535;

    // Every connection needs a socket of the operating system, and their number
    // is limited. Virtual threads alone would open thousands at once.
    private static final int MAX_CONNECTIONS = 500;

    private final int connectTimeoutMillis;
    private final int bannerTimeoutMillis;

    public PortScanner(int connectTimeoutMillis, int bannerTimeoutMillis) {
        this.connectTimeoutMillis = connectTimeoutMillis;
        this.bannerTimeoutMillis = bannerTimeoutMillis;
    }

    public List<PortResult> scan(int first, int last) throws InterruptedException {

        if (first < 1 || last > MAX_PORT || first > last) {
            throw new IllegalArgumentException("The ports must be between 1 and " + MAX_PORT + ".");
        }

        Semaphore connections = new Semaphore(MAX_CONNECTIONS);
        List<Future<Optional<PortResult>>> futures = new ArrayList<>();
        List<PortResult> open = new ArrayList<>();

        // One virtual thread for each port. Most of the time they only wait.
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {

            for (int port = first; port <= last; port++) {
                int current = port;
                futures.add(executor.submit(() -> {
                    connections.acquire();
                    try {
                        return check(current);
                    } finally {
                        connections.release();
                    }
                }));
            }

            // The futures are in the order of the ports, so the result is sorted.
            for (Future<Optional<PortResult>> future : futures) {
                future.get().ifPresent(open::add);
            }
        } catch (ExecutionException e) {
            throw new IllegalStateException("A port could not be checked.", e.getCause());
        }

        return open;
    }

    // A port is open if a program accepts the connection.
    private Optional<PortResult> check(int port) {

        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), connectTimeoutMillis);
            return Optional.of(new PortResult(port, KnownPorts.nameOf(port), readBanner(socket)));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    // Some services, for example SSH and SMTP, introduce themselves. The
    // scanner only listens and never sends anything.
    private String readBanner(Socket socket) {

        try {
            socket.setSoTimeout(bannerTimeoutMillis);
            InputStream input = socket.getInputStream();
            byte[] buffer = new byte[80];
            int length = input.read(buffer);

            // Unprintable characters could change the colors of the console.
            return length <= 0 ? "" : new String(buffer, 0, length, StandardCharsets.US_ASCII)
                    .replaceAll("[^\\x20-\\x7E]", " ").strip();
        } catch (IOException e) {
            // Most services wait for a request first.
            return "";
        }
    }
}
