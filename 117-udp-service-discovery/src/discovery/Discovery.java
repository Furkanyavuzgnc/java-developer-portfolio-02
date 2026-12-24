// 117-Discovery.java
// Author: Furkan Yavuz Genç
// Description: Sends and receives the messages with UDP multicast.

package discovery;

import discovery.Message.Alive;
import discovery.Message.Bye;
import discovery.Message.Query;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.MulticastSocket;
import java.net.NetworkInterface;
import java.net.StandardSocketOptions;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/*
 * A multicast packet is sent to a group address and is received by everybody
 * who has joined this group. Nobody needs to know the addresses of the others.
 *
 * This project uses only the loopback interface, so the packets never leave
 * the computer. Several programs can find each other on the same machine.
 */
public final class Discovery implements AutoCloseable {

    // Addresses starting with 239 are reserved for private groups.
    private static final String GROUP = "239.7.11.17";
    private static final int PORT = 45117;

    private static final long HEARTBEAT_MILLIS = 1000;

    // Three heartbeats may get lost, because UDP gives no guarantee.
    private static final long TIMEOUT_MILLIS = 3500;

    private static final int MAX_PACKET = 512;

    private final InetSocketAddress group;
    private final NetworkInterface network;
    private final MulticastSocket socket;
    private final ServiceTable table;
    private final Map<UUID, ServiceInfo> ownServices = new ConcurrentHashMap<>();
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor(
            Thread.ofPlatform().daemon().name("discovery-timer").factory());

    public Discovery(DiscoveryListener listener) throws IOException {

        InetAddress loopback = InetAddress.ofLiteral("127.0.0.1");
        InetAddress address = InetAddress.ofLiteral(GROUP);

        table = new ServiceTable(TIMEOUT_MILLIS, () -> System.nanoTime() / 1_000_000, listener);
        group = new InetSocketAddress(address, PORT);
        network = NetworkInterface.getByInetAddress(loopback);

        // Windows wants the address of the interface here, other systems the
        // address of the group.
        boolean windows = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("windows");

        // The option "reuse address" is set by MulticastSocket itself. That is
        // why several programs can use the same port.
        socket = new MulticastSocket(new InetSocketAddress(windows ? loopback : address, PORT));

        try {
            socket.setOption(StandardSocketOptions.IP_MULTICAST_IF, network);
            socket.setOption(StandardSocketOptions.IP_MULTICAST_LOOP, true);
            // 0 hops: no router and no other computer gets the packets.
            socket.setTimeToLive(0);
            socket.joinGroup(group, network);
        } catch (IOException e) {
            socket.close();
            throw e;
        }

        Thread.ofPlatform().daemon().name("discovery-receiver").start(this::receiveAll);
        timer.scheduleAtFixedRate(this::sendHeartbeats, HEARTBEAT_MILLIS, HEARTBEAT_MILLIS, TimeUnit.MILLISECONDS);

        // Ask immediately instead of waiting for the next heartbeats.
        send(new Query());
    }

    private void receiveAll() {

        byte[] buffer = new byte[MAX_PACKET];

        while (!socket.isClosed()) {
            try {
                // The length must be reset for every packet.
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);
                Message.decode(packet.getData(), packet.getLength()).ifPresent(this::handle);
            } catch (IOException e) {
                // A single broken packet is not important. If the socket was
                // closed, the loop ends.
            }
        }
    }

    private void handle(Message message) {
        switch (message) {
            case Query() -> sendAlive();
            case Alive(var service) -> table.alive(service);
            case Bye(var id) -> table.bye(id);
        }
    }

    private void sendHeartbeats() {
        sendAlive();
        table.removeSilent();
    }

    private void sendAlive() {
        ownServices.values().forEach(service -> send(new Alive(service)));
    }

    // A lost packet is no problem, the next heartbeat follows soon. That is
    // also the reason why errors are ignored here.
    private void send(Message message) {
        try {
            byte[] data = message.encode();
            socket.send(new DatagramPacket(data, data.length, group));
        } catch (IOException e) {
            // See above.
        }
    }

    public void announce(ServiceInfo service) {
        ownServices.put(service.id(), service);
        send(new Alive(service));
    }

    // Returns false if this program does not offer such a service.
    public boolean withdraw(String name) {

        List<ServiceInfo> found = ownServices.values().stream()
                .filter(service -> service.name().equals(name)).toList();

        for (ServiceInfo service : found) {
            ownServices.remove(service.id());
            send(new Bye(service.id()));
        }

        return !found.isEmpty();
    }

    // Everything that is known at the moment, including the own services.
    public List<ServiceInfo> services() {
        return table.services();
    }

    @Override
    public void close() throws IOException {
        timer.shutdownNow();
        ownServices.keySet().forEach(id -> send(new Bye(id)));
        socket.leaveGroup(group, network);
        socket.close();
    }
}
