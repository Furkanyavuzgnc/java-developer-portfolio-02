// 117-ServiceTable.java
// Author: Furkan Yavuz Genç
// Description: Remembers which services were heard recently. It knows
// nothing about the network.

package discovery;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;

final class ServiceTable {

    // Protects the memory against somebody who invents endless services.
    private static final int MAX_SERVICES = 1000;

    private record Entry(ServiceInfo service, long lastSeen) {
    }

    private final Map<UUID, Entry> entries = new HashMap<>();
    private final long timeoutMillis;
    private final LongSupplier clock;
    private final DiscoveryListener listener;

    // The clock is a parameter, so tests do not have to wait.
    ServiceTable(long timeoutMillis, LongSupplier clock, DiscoveryListener listener) {
        this.timeoutMillis = timeoutMillis;
        this.clock = clock;
        this.listener = listener;
    }

    synchronized void alive(ServiceInfo service) {

        if (entries.size() >= MAX_SERVICES && !entries.containsKey(service.id())) {
            return;
        }

        if (entries.put(service.id(), new Entry(service, clock.getAsLong())) == null) {
            listener.appeared(service);
        }
    }

    synchronized void bye(UUID id) {
        Entry entry = entries.remove(id);
        if (entry != null) {
            listener.disappeared(entry.service(), "said goodbye");
        }
    }

    // A crashed program cannot say goodbye. It is recognized by its silence.
    synchronized void removeSilent() {

        long now = clock.getAsLong();

        entries.values().removeIf(entry -> {
            if (now - entry.lastSeen() <= timeoutMillis) {
                return false;
            }
            listener.disappeared(entry.service(), "no sign of life");
            return true;
        });
    }

    synchronized List<ServiceInfo> services() {
        return entries.values().stream().map(Entry::service)
                .sorted(Comparator.comparing(ServiceInfo::type).thenComparing(ServiceInfo::name)
                        .thenComparing(ServiceInfo::id))
                .toList();
    }
}
