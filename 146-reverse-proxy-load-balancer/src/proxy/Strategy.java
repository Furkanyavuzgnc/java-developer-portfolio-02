// 146-Strategy.java
// Author: Furkan Yavuz Genç
// Description: Decides which server gets the next request.

package proxy;

import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.CRC32;

// The LoadBalancer calls it from one thread at a time. The list is not empty.
public interface Strategy {

    Backend choose(List<Backend> candidates, String client);

    static Strategy of(String name) {
        return switch (name) {
            case "round-robin" -> new RoundRobin();
            case "least-connections" -> new LeastConnections();
            case "client-hash" -> new ClientHash();
            default -> throw new IllegalArgumentException("Unknown strategy: " + name);
        };
    }

    /*
     * One after another, also with different weights. For the weights 3 and 1,
     * the simple order would be A A A B. Here it is A A B A: in every round, all
     * servers collect their weight, and the richest one pays the total.
     */
    final class RoundRobin implements Strategy {

        private final Map<Backend, Integer> credits = new HashMap<>();

        @Override
        public Backend choose(List<Backend> candidates, String client) {
            int total = 0;
            Backend best = null;
            for (Backend backend : candidates) {
                total += backend.weight();
                int credit = credits.merge(backend, backend.weight(), Integer::sum);
                if (best == null || credit > credits.get(best)) {
                    best = backend;
                }
            }
            credits.merge(best, -total, Integer::sum);
            return best;
        }
    }

    // Good if some requests need much more time than others.
    final class LeastConnections implements Strategy {

        private final RoundRobin equal = new RoundRobin();

        @Override
        public Backend choose(List<Backend> candidates, String client) {
            double least = candidates.stream().mapToDouble(LeastConnections::load).min().orElseThrow();
            return equal.choose(candidates.stream().filter(backend -> load(backend) == least).toList(), client);
        }

        private static double load(Backend backend) {
            return (double) backend.active() / backend.weight();
        }
    }

    /*
     * The same client always gets the same server, for example because its
     * shopping cart is stored there. If a server is missing, only its own
     * clients move ("rendezvous hashing"). With "hash % number of servers",
     * almost everybody would move.
     */
    final class ClientHash implements Strategy {

        @Override
        public Backend choose(List<Backend> candidates, String client) {
            return candidates.stream().max(Comparator.comparingDouble(backend -> score(backend, client))).orElseThrow();
        }

        // -weight / ln(x) for a random x between 0 and 1 respects the weights.
        private static double score(Backend backend, String client) {
            CRC32 crc = new CRC32();
            crc.update((client + "|" + backend.address()).getBytes(StandardCharsets.UTF_8));
            long mixed = crc.getValue() * 0x9E3779B97F4A7C15L;
            double x = ((mixed >>> 11) + 0.5) / (1L << 53);
            return -backend.weight() / Math.log(x);
        }
    }
}
