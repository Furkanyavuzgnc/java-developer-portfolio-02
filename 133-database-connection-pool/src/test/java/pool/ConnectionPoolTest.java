// 133-ConnectionPoolTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the pool with an H2 database in memory.

package pool;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLTimeoutException;
import java.sql.Statement;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(30)
class ConnectionPoolTest {

    private final String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
    private final List<Connection> real = new CopyOnWriteArrayList<>();
    private final List<LeakReport> leaks = new CopyOnWriteArrayList<>();
    private final AtomicInteger failures = new AtomicInteger();
    private ConnectionPool pool;

    @BeforeEach
    void createPool() throws SQLException {
        pool = create(PoolConfig.ofSize(2).withMaxWait(Duration.ofMillis(200)));
        try (Connection connection = pool.getConnection()) {
            execute(connection, "create table number (value_ int)");
        }
    }

    @AfterEach
    void closePool() {
        pool.close();
    }

    private ConnectionPool create(PoolConfig config) {
        return new ConnectionPool(() -> {
            if (failures.getAndUpdate(n -> Math.max(0, n - 1)) > 0) {
                throw new SQLException("The database is not available.");
            }
            Connection connection = DriverManager.getConnection(url);
            real.add(connection);
            return connection;
        }, config, leaks::add);
    }

    private static void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private int count() throws SQLException {
        try (Connection connection = pool.getConnection(); Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("select count(*) from number")) {
            result.next();
            return result.getInt(1);
        }
    }

    @Test
    void connectionsAreUsedAgain() throws SQLException {
        for (int i = 0; i < 10; i++) {
            count();
        }
        assertEquals(1, real.size());
        assertEquals(new ConnectionPool.Statistics(1, 0, 0, 1), pool.statistics());
    }

    @Test
    void neverOpensMoreThanTheMaximum() throws SQLException {
        Connection first = pool.getConnection();
        try (Connection _ = pool.getConnection()) {
            assertThrows(SQLTimeoutException.class, pool::getConnection);
        }
        pool.getConnection().close();
        first.close();
        assertEquals(2, real.size());
    }

    @Test
    void theNextUserSeesNoTracesOfTheLastOne() throws SQLException {

        Connection first = pool.getConnection();
        first.setAutoCommit(false);
        first.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
        execute(first, "insert into number values (1)");
        first.close();

        try (Connection second = pool.getConnection()) {
            assertTrue(second.getAutoCommit());
            assertEquals(Connection.TRANSACTION_READ_COMMITTED, second.getTransactionIsolation());
        }
        assertEquals(0, count(), "The change without a commit must be gone.");
        assertEquals(1, real.size());
    }

    @Test
    void aClosedConnectionCannotBeUsedAnyMore() throws SQLException {

        Connection first = pool.getConnection();
        Statement statement = first.createStatement();
        first.close();
        first.close();

        assertTrue(first.isClosed());
        assertFalse(first.isValid(1));
        assertTrue(statement.isClosed());
        assertThrows(SQLException.class, first::createStatement);
        assertThrows(SQLException.class, statement::getConnection);

        // Closing twice must not create an additional permit.
        try (Connection a = pool.getConnection(); Connection b = pool.getConnection()) {
            assertNotEquals(a, b);
            first.close();
            assertThrows(SQLTimeoutException.class, pool::getConnection);
        }
    }

    @Test
    void theRealConnectionIsNeverRevealed() throws SQLException {
        try (Connection connection = pool.getConnection();
             PreparedStatement statement = connection.prepareStatement("select ?")) {
            assertSame(connection, statement.getConnection());
            assertSame(connection, connection.unwrap(Connection.class));
            statement.setInt(1, 5);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                assertEquals(5, result.getInt(1));
            }
        }
    }

    @Test
    void databaseErrorsArriveUnchanged() throws SQLException {
        try (Connection connection = pool.getConnection()) {
            SQLException error = assertThrows(SQLException.class, () -> execute(connection, "select nonsense"));
            assertEquals("42S22", error.getSQLState());
        }
    }

    @Test
    void brokenConnectionsAreReplaced() throws Exception {

        // Broken while it is borrowed
        try (Connection _ = pool.getConnection()) {
            real.getFirst().close();
        }
        assertEquals(0, pool.statistics().idle());

        // Broken while it is idle
        pool.close();
        pool = create(PoolConfig.ofSize(2).withCheckAfter(Duration.ZERO));
        count();
        real.getLast().close();
        assertEquals(0, count());
        assertEquals(2, pool.statistics().opened());
    }

    @Test
    void oldConnectionsAreReplaced() throws Exception {
        pool.close();
        pool = create(PoolConfig.ofSize(1).withMaxLifetime(Duration.ofMillis(50)));
        count();
        Connection old = real.getLast();
        Thread.sleep(80);
        count();
        assertTrue(old.isClosed());
        assertNotSame(old, real.getLast());
    }

    @Test
    void failedAttemptsDoNotMakeThePoolSmaller() throws SQLException {
        pool.close();
        pool = create(PoolConfig.ofSize(1).withMaxWait(Duration.ofMillis(100)));
        failures.set(5);
        for (int i = 0; i < 5; i++) {
            SQLException error = assertThrows(SQLException.class, pool::getConnection);
            assertEquals("The database is not available.", error.getMessage());
        }
        assertEquals(0, count());
    }

    @Test
    void leaksAreReportedOnceWithTheirPlace() throws Exception {
        pool.close();
        pool = create(PoolConfig.ofSize(1).withLeakThreshold(Duration.ofMillis(40)));
        Connection forgotten = pool.getConnection();
        Thread.sleep(250);
        assertEquals(1, leaks.size());
        assertTrue(leaks.getFirst().origin().getStackTrace().length > 0);
        assertEquals(Thread.currentThread().getName(), leaks.getFirst().threadName());
        forgotten.close();
    }

    @Test
    void closingThePoolClosesAllConnections() throws SQLException {
        Connection borrowed = pool.getConnection();
        pool.getConnection().close();
        pool.close();
        assertThrows(SQLException.class, pool::getConnection);

        // The borrowed one can finish its work.
        execute(borrowed, "insert into number values (1)");
        borrowed.close();
        for (Connection connection : real) {
            assertTrue(connection.isClosed());
        }
    }

    @Test
    void manyThreadsShareFewConnections() throws Exception {

        pool.close();
        pool = create(PoolConfig.ofSize(4));
        real.clear();
        AtomicInteger active = new AtomicInteger();
        AtomicInteger maximum = new AtomicInteger();

        try (ExecutorService threads = Executors.newFixedThreadPool(32)) {
            List<Future<?>> tasks = new ArrayList<>();
            for (int i = 0; i < 4_000; i++) {
                boolean commit = i % 2 == 0;
                tasks.add(threads.submit(() -> {
                    try (Connection connection = pool.getConnection()) {
                        maximum.accumulateAndGet(active.incrementAndGet(), Math::max);
                        connection.setAutoCommit(false);
                        execute(connection, "insert into number values (1)");
                        if (commit) {
                            connection.commit();
                        }
                        active.decrementAndGet();
                    }
                    return null;
                }));
            }
            for (Future<?> task : tasks) {
                task.get();
            }
        }

        assertEquals(2_000, count());
        assertTrue(maximum.get() <= 4);
        assertTrue(real.size() <= 4);
        assertEquals(0, pool.statistics().borrowed());
    }
}
