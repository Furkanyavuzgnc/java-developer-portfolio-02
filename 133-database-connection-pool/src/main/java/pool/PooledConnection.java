// 133-PooledConnection.java
// Author: Furkan Yavuz Genç
// Description: A real connection together with the information that the pool
// needs.

package pool;

import java.sql.Connection;
import java.sql.SQLException;

final class PooledConnection {

    private static final int CHECK_SECONDS = 2;

    private final Connection real;
    private final long createdAt = System.nanoTime();
    private long lastUsed = createdAt;

    // The settings of a new connection. They are restored after each use.
    private final boolean autoCommit;
    private final boolean readOnly;
    private final int isolation;
    private final String schema;

    PooledConnection(Connection real) throws SQLException {
        this.real = real;
        this.autoCommit = real.getAutoCommit();
        this.readOnly = real.isReadOnly();
        this.isolation = real.getTransactionIsolation();
        this.schema = real.getSchema();
    }

    Connection real() {
        return real;
    }

    // Can this connection be given to the next user?
    boolean isUsable(PoolConfig config) {

        long now = System.nanoTime();

        if (now - createdAt > config.maxLifetime().toNanos()) {
            return false;
        }
        // The test needs a round trip to the database. It is unnecessary if
        // the connection was working a moment ago.
        if (now - lastUsed <= config.checkAfter().toNanos()) {
            return true;
        }

        try {
            return real.isValid(CHECK_SECONDS);
        } catch (SQLException e) {
            return false;
        }
    }

    // Removes all traces of the last user. Returns false if this is impossible.
    boolean reset() {

        try {
            if (real.isClosed()) {
                return false;
            }
            if (!real.getAutoCommit()) {
                // Changes without a commit must not be saved by the next user.
                real.rollback();
            }
            if (real.isReadOnly() != readOnly) {
                real.setReadOnly(readOnly);
            }
            if (real.getTransactionIsolation() != isolation) {
                real.setTransactionIsolation(isolation);
            }
            if (schema != null && !schema.equals(real.getSchema())) {
                real.setSchema(schema);
            }
            if (real.getAutoCommit() != autoCommit) {
                real.setAutoCommit(autoCommit);
            }
            real.clearWarnings();
            lastUsed = System.nanoTime();
            return true;
        } catch (SQLException e) {
            return false;
        }
    }

    void closeQuietly() {
        try {
            real.close();
        } catch (SQLException e) {
            // It is thrown away anyway.
        }
    }
}
