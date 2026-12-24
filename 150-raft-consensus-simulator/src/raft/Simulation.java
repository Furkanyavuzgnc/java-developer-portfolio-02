// 150-Simulation.java
// Author: Furkan Yavuz Genç
// Description: A world with its own time, an unreliable network and servers
// that can crash.

package raft;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;

/*
 * The simulated time jumps from one event to the next, so an hour takes less
 * than a second. All random decisions come from one seed: the same seed always
 * gives exactly the same story. A mistake that happens once in a million hours
 * can be found and examined in peace.
 */
public final class Simulation {

    private static final int MIN_DELAY = 10;
    private static final int MAX_DELAY = 60;

    // A message on its way. number: decides if two arrive at the same time
    public record Delivery(long sent, long arrives, long number, Message message) {
    }

    private final Random random;
    private final Storage[] storages;
    // null: the server has crashed
    private final Server[] servers;
    // Servers can only reach others in the same group.
    private final int[] groups;
    private final PriorityQueue<Delivery> deliveries = new PriorityQueue<>(
            Comparator.comparingLong(Delivery::arrives).thenComparingLong(Delivery::number));
    private final SafetyChecker checker = new SafetyChecker();
    private final boolean forgetful;

    private long now;
    private long deliveryCount;
    private double lossRate;

    public Simulation(int serverCount, long seed) {
        this(serverCount, seed, false);
    }

    // forgetful: a deliberate mistake for testing the SafetyChecker. The
    // servers forget their vote in a crash.
    public Simulation(int serverCount, long seed, boolean forgetful) {
        this.random = new Random(seed);
        this.forgetful = forgetful;
        this.storages = new Storage[serverCount];
        this.servers = new Server[serverCount];
        this.groups = new int[serverCount];
        for (int i = 0; i < serverCount; i++) {
            storages[i] = new Storage();
            restart(i);
        }
    }

    // ----- Time -----

    // Executes everything that happens until this time.
    public void runUntil(long time) {
        while (true) {
            long next = nextEvent();
            if (next > time) {
                now = Math.max(now, time);
                return;
            }
            now = Math.max(now, next);
            step();
            checker.check(servers);
        }
    }

    private long nextEvent() {
        long next = deliveries.isEmpty() ? Long.MAX_VALUE : deliveries.peek().arrives;
        for (Server server : servers) {
            if (server != null) {
                next = Math.min(next, server.nextAction());
            }
        }
        return next;
    }

    private void step() {
        if (!deliveries.isEmpty() && deliveries.peek().arrives <= now) {
            Message message = deliveries.poll().message;
            if (isConnected(message.from(), message.to()) && servers[message.to()] != null) {
                servers[message.to()].receive(message, now);
            }
            return;
        }
        for (Server server : servers) {
            if (server != null) {
                server.tick(now);
            }
        }
    }

    private void send(Message message) {
        // Lost messages are removed immediately.
        if (random.nextDouble() >= lossRate && isConnected(message.from(), message.to())) {
            long delay = MIN_DELAY + random.nextInt(MAX_DELAY - MIN_DELAY);
            deliveries.add(new Delivery(now, now + delay, deliveryCount++, message));
        }
    }

    // ----- Changing the world -----

    public void crash(int id) {
        servers[id] = null;
    }

    public void restart(int id) {
        if (servers[id] == null) {
            if (forgetful) {
                storages[id].vote(Storage.NOBODY);
            }
            servers[id] = new Server(id, servers.length, storages[id], this::send, random, now);
        }
    }

    // All servers of the list are separated from the others.
    public void split(List<Integer> separated) {
        for (int i = 0; i < groups.length; i++) {
            groups[i] = separated.contains(i) ? 1 : 0;
        }
    }

    public void heal() {
        split(List.of());
    }

    public void setLossRate(double rate) {
        lossRate = rate;
    }

    // Returns false if there is no leader. With a split network, there can be
    // an old and a new leader; a client does not know which one is right.
    public boolean submit(String command) {
        List<Server> leaders = leaders();
        return !leaders.isEmpty() && leaders.get(random.nextInt(leaders.size())).submit(command);
    }

    // ----- Information -----

    public long now() {
        return now;
    }

    public int serverCount() {
        return servers.length;
    }

    // null if it has crashed
    public Server server(int id) {
        return servers[id];
    }

    // The log on the disk, also of crashed servers
    public List<Entry> log(int id) {
        return storages[id].entries();
    }

    public List<Server> leaders() {
        List<Server> result = new ArrayList<>();
        for (Server server : servers) {
            if (server != null && server.role() == Server.Role.LEADER) {
                result.add(server);
            }
        }
        return result;
    }

    public boolean isConnected(int a, int b) {
        return groups[a] == groups[b];
    }

    public List<Delivery> deliveries() {
        return List.copyOf(deliveries);
    }

    // All commands that are final somewhere, in the correct order
    public List<Entry> finalEntries() {
        return checker.finalEntries();
    }

    public int elections() {
        return checker.elections();
    }
}
