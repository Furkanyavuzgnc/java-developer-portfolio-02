// 133-ConnectionPool.java
// Author: Furkan Yavuz Genç
// Description: Keeps connections open and lends them to threads, because
// opening a connection is slow.

package pool;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.sql.SQLTimeoutException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Logger;

/*
 * The semaphore has one permit for each allowed connection. Who has a permit
 * may take an idle connection or open a new one. It is fair: the thread that
 * waits longest is the next one.
 *
 * DataSource is the standard interface of Java, so this pool can be used by
 * every library that works with databases.
 */
public final class ConnectionPool implements DataSource, AutoCloseable {

    public record Statistics(int idle, int borrowed, int waiting, long opened) {
    }

    private final ConnectionFactory factory;
    private final PoolConfig config;
    private final Consumer<LeakReport> leakListener;
    private final Semaphore permits;
    private final Set<Lease> leases = ConcurrentHashMap.newKeySet();
    private final Thread watcher;

    // Protected by the lock of this object. The last returned connection is
    // used first. The others get old and are replaced when the load is low.
    private final Deque<PooledConnection> idle = new ArrayDeque<>();
    private boolean closed;
    private long opened;

    public ConnectionPool(ConnectionFactory factory, PoolConfig config, Consumer<LeakReport> leakListener) {
        this.factory = factory;
        this.config = config;
        this.leakListener = leakListener;
        this.permits = new Semaphore(config.maxSize(), true);
        this.watcher = Thread.ofPlatform().daemon().name("pool-watcher").start(this::watch);
    }

    @Override
    public Connection getConnection() throws SQLException {

        try {
            if (!permits.tryAcquire(config.maxWait().toNanos(), TimeUnit.NANOSECONDS)) {
                throw new SQLTimeoutException("No connection was free after " + config.maxWait().toMillis()
                        + " ms. " + statistics(), "08001");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("The thread was interrupted while waiting for a connection.", e);
        }

        try {
            Lease lease = new Lease(this, takeOrOpen());
            leases.add(lease);
            return lease.proxy();
        } catch (Throwable e) {
            // Without this line, every failed attempt would make the pool
            // smaller until nothing is left.
            permits.release();
            throw e;
        }
    }

    // Slow operations are done without the lock, so other threads can go on.
    private PooledConnection takeOrOpen() throws SQLException {

        while (true) {

            PooledConnection connection;

            synchronized (this) {
                checkOpen();
                connection = idle.pollFirst();
            }

            if (connection == null) {
                PooledConnection created = new PooledConnection(factory.open());
                synchronized (this) {
                    opened++;
                }
                return created;
            }
            if (connection.isUsable(config)) {
                return connection;
            }

            connection.closeQuietly();
        }
    }

    void giveBack(Lease lease) {

        leases.remove(lease);
        PooledConnection connection = lease.connection();

        try {
            boolean clean = connection.reset();
            boolean kept = false;

            synchronized (this) {
                if (clean && !closed) {
                    idle.addFirst(connection);
                    kept = true;
                }
            }

            if (!kept) {
                connection.closeQuietly();
            }
        } finally {
            // At the very end, so the next thread finds the idle connection.
            permits.release();
        }
    }

    // Looks for connections that somebody forgot to close.
    private void watch() {

        long pause = Math.max(10, config.leakThreshold().toMillis() / 4);

        try {
            while (true) {
                Thread.sleep(pause);
                for (Lease lease : leases) {
                    LeakReport report = lease.checkLeak(config.leakThreshold().toNanos());
                    if (report != null) {
                        report(report);
                    }
                }
            }
        } catch (InterruptedException e) {
            // The pool was closed.
        }
    }

    // A mistake in the listener must not end the watching.
    private void report(LeakReport report) {
        try {
            leakListener.accept(report);
        } catch (RuntimeException e) {
            Logger.getLogger(ConnectionPool.class.getName()).warning("The leak listener failed: " + e);
        }
    }

    public Statistics statistics() {
        int borrowed = leases.size();
        synchronized (this) {
            return new Statistics(idle.size(), borrowed, permits.getQueueLength(), opened);
        }
    }

    // Idle connections are closed now, borrowed ones when they come back.
    @Override
    public void close() {

        Deque<PooledConnection> remaining;

        synchronized (this) {
            closed = true;
            remaining = new ArrayDeque<>(idle);
            idle.clear();
        }

        watcher.interrupt();
        remaining.forEach(PooledConnection::closeQuietly);
    }

    private void checkOpen() throws SQLException {
        if (closed) {
            throw new SQLException("The pool is closed.", "08003");
        }
    }

    // ----- Methods of DataSource that this pool does not need -----

    @Override
    public Connection getConnection(String user, String password) throws SQLException {
        throw new SQLFeatureNotSupportedException("All connections of this pool have the same user.");
    }

    @Override
    public PrintWriter getLogWriter() {
        return null;
    }

    @Override
    public void setLogWriter(PrintWriter out) throws SQLException {
        throw new SQLFeatureNotSupportedException();
    }

    @Override
    public void setLoginTimeout(int seconds) throws SQLException {
        throw new SQLFeatureNotSupportedException("Please use PoolConfig.");
    }

    @Override
    public int getLoginTimeout() {
        return Math.toIntExact(config.maxWait().toSeconds());
    }

    @Override
    public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        throw new SQLFeatureNotSupportedException();
    }

    @Override
    public <T> T unwrap(Class<T> type) throws SQLException {
        if (type.isInstance(this)) {
            return type.cast(this);
        }
        throw new SQLException("This pool is not a " + type.getName() + ".");
    }

    @Override
    public boolean isWrapperFor(Class<?> type) {
        return type.isInstance(this);
    }
}
