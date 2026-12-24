// 133-PoolConfig.java
// Author: Furkan Yavuz Genç
// Description: The settings of the pool.

package pool;

import java.time.Duration;

/*
 * maxSize:       more connections are never open at the same time
 * maxWait:       how long a thread waits for a free connection
 * maxLifetime:   older connections are replaced. Databases and firewalls close
 *                very old connections without telling the program.
 * checkAfter:    connections that were not used for this time are tested first
 * leakThreshold: a warning is created if a connection is not returned in time
 */
public record PoolConfig(int maxSize, Duration maxWait, Duration maxLifetime, Duration checkAfter,
                         Duration leakThreshold) {

    public PoolConfig {
        if (maxSize < 1) {
            throw new IllegalArgumentException("The pool needs at least one connection.");
        }
    }

    public static PoolConfig ofSize(int maxSize) {
        return new PoolConfig(maxSize, Duration.ofSeconds(5), Duration.ofMinutes(30), Duration.ofSeconds(1),
                Duration.ofSeconds(30));
    }

    public PoolConfig withMaxWait(Duration value) {
        return new PoolConfig(maxSize, value, maxLifetime, checkAfter, leakThreshold);
    }

    public PoolConfig withMaxLifetime(Duration value) {
        return new PoolConfig(maxSize, maxWait, value, checkAfter, leakThreshold);
    }

    public PoolConfig withCheckAfter(Duration value) {
        return new PoolConfig(maxSize, maxWait, maxLifetime, value, leakThreshold);
    }

    public PoolConfig withLeakThreshold(Duration value) {
        return new PoolConfig(maxSize, maxWait, maxLifetime, checkAfter, value);
    }
}
