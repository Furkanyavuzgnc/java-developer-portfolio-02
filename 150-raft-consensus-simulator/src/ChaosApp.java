// 150-ChaosApp.java
// Author: Furkan Yavuz Genç
// Description: Runs thousands of random disasters and checks that no promise
// is ever broken.

import raft.Entry;
import raft.Server;
import raft.Simulation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class ChaosApp {

    private static final int EVENTS = 200;

    private static long simulatedMillis;
    private static long finalEntries;
    private static long elections;

    public static void main(String[] args) {

        int worlds = args.length > 0 && args[0].matches("[1-9]\\d{0,6}") ? Integer.parseInt(args[0]) : 2_000;

        System.out.println("===== RAFT CHAOS TEST =====");
        System.out.println("Every world has crashes, restarts, network splits and lost messages.\n");

        System.out.println("Correct servers: " + worlds + " worlds");
        long start = System.nanoTime();
        int broken = run(worlds, false);
        System.out.printf(Locale.ROOT, "  %,d simulated hours in %.1f seconds%n", simulatedMillis / 3_600_000,
                (System.nanoTime() - start) / 1e9);
        System.out.printf(Locale.ROOT, "  %,d elections and %,d final entries%n", elections, finalEntries);
        System.out.println(broken == 0 ? "  No promise was broken.\n" : "  BROKEN WORLDS: " + broken + "\n");

        System.out.println("Servers that forget their vote in a crash (a deliberate mistake):");
        run(worlds, true);
    }

    // Returns the number of worlds with a mistake. Forgetful servers stop after
    // the first one.
    private static int run(int worlds, boolean forgetful) {
        int broken = 0;
        for (int seed = 0; seed < worlds; seed++) {
            try {
                runWorld(seed, forgetful);
            } catch (IllegalStateException e) {
                broken++;
                System.out.println("  World " + seed + ": " + e.getMessage());
                if (forgetful) {
                    return broken;
                }
            }
        }
        if (forgetful) {
            System.out.println("  Nothing was found. Please try more worlds.");
        }
        return broken;
    }

    private static void runWorld(int seed, boolean forgetful) {

        Random random = new Random(seed);
        int servers = 3 + 2 * random.nextInt(2);
        Simulation simulation = new Simulation(servers, seed, forgetful);
        long time = 0;
        int command = 0;

        for (int i = 0; i < EVENTS; i++) {
            time += random.nextInt(i % 20 == 0 ? 60_000 : 400);
            simulation.runUntil(time);
            int id = random.nextInt(servers);
            switch (random.nextInt(13)) {
                case 0, 1 -> simulation.crash(id);
                case 10, 11, 12 -> {
                    // A very fast restart: the others are still voting.
                    simulation.crash(id);
                    simulation.restart(id);
                }
                case 2, 3, 4 -> simulation.restart(id);
                case 5 -> simulation.split(randomServers(random, servers));
                case 6 -> simulation.heal();
                case 7 -> simulation.setLossRate(random.nextInt(3) * 0.2);
                default -> simulation.submit("x=" + ++command);
            }
        }

        // After the storm, the servers must work normally again.
        simulation.heal();
        simulation.setLossRate(0);
        for (int id = 0; id < servers; id++) {
            simulation.restart(id);
        }
        List<Entry> before = simulation.finalEntries();
        simulation.runUntil(time + 10_000);
        require(simulation.submit("last=1"), "There is no leader after 10 quiet seconds.");
        simulation.runUntil(time + 12_000);

        List<Entry> entries = simulation.finalEntries();
        require(entries.getLast().command().equals("last=1"), "The last command is not final.");
        require(entries.subList(0, before.size()).equals(before), "Final entries have changed.");

        for (int id = 0; id < servers; id++) {
            Server server = simulation.server(id);
            require(server.log().equals(entries) && server.data().equals(simulation.server(0).data()),
                    "The servers are different.");
        }

        simulatedMillis += simulation.now();
        finalEntries += entries.size();
        elections += simulation.elections();
    }

    private static List<Integer> randomServers(Random random, int servers) {
        List<Integer> result = new ArrayList<>();
        for (int id = 0; id < servers; id++) {
            if (random.nextBoolean()) {
                result.add(id);
            }
        }
        return result;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
