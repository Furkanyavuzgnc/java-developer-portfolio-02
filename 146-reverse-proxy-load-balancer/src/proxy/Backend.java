// 146-Backend.java
// Author: Furkan Yavuz Genç
// Description: One of the servers behind the proxy.

package proxy;

import java.net.URI;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/*
 * A single failed request can have many reasons. So the state only changes
 * after several results of the same kind in a row.
 */
public final class Backend {

    private final URI address;
    private final int weight;
    private final AtomicInteger active = new AtomicInteger();
    private final AtomicLong requests = new AtomicLong();
    private final AtomicLong errors = new AtomicLong();

    private volatile boolean healthy = true;
    private int failuresInARow;
    private int successesInARow;

    // weight 2 = gets twice as many requests as a server with weight 1
    public Backend(URI address, int weight) {
        this.address = address;
        this.weight = weight;
    }

    public URI address() {
        return address;
    }

    public int weight() {
        return weight;
    }

    public boolean isHealthy() {
        return healthy;
    }

    // Requests that are not finished yet
    public int active() {
        return active.get();
    }

    public long requests() {
        return requests.get();
    }

    public long errors() {
        return errors.get();
    }

    void started() {
        active.incrementAndGet();
        requests.incrementAndGet();
    }

    void finished() {
        active.decrementAndGet();
    }

    void requestFailed() {
        errors.incrementAndGet();
    }

    // Returns true if the server has just become unhealthy.
    synchronized boolean failure(int limit) {
        successesInARow = 0;
        if (++failuresInARow >= limit && healthy) {
            healthy = false;
            return true;
        }
        return false;
    }

    // Returns true if the server has just become healthy again.
    synchronized boolean success(int limit) {
        failuresInARow = 0;
        if (++successesInARow >= limit && !healthy) {
            healthy = true;
            return true;
        }
        return false;
    }

    @Override
    public String toString() {
        return address.toString();
    }
}
