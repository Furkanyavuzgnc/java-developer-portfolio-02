// 146-LoadBalancer.java
// Author: Furkan Yavuz Genç
// Description: Knows all servers and gives a healthy one to every request.

package proxy;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class LoadBalancer {

    private final List<Backend> backends;
    private final Strategy strategy;

    public LoadBalancer(List<Backend> backends, Strategy strategy) {
        this.backends = List.copyOf(backends);
        this.strategy = strategy;
    }

    public List<Backend> backends() {
        return backends;
    }

    // tried: servers that have already failed for this request. Choosing and
    // counting must be one step, otherwise simultaneous requests would all see
    // the same "least busy" server.
    synchronized Optional<Backend> acquire(String client, Set<Backend> tried) {

        List<Backend> candidates = backends.stream()
                .filter(backend -> backend.isHealthy() && !tried.contains(backend)).toList();

        if (candidates.isEmpty()) {
            return Optional.empty();
        }

        Backend backend = strategy.choose(candidates, client);
        backend.started();
        return Optional.of(backend);
    }
}
