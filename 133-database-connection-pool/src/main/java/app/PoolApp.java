// 133-PoolApp.java
// Author: Furkan Yavuz Genç
// Description: Shows the advantage of the pool and what happens when a
// connection is not closed.

package app;

import pool.ConnectionFactory;
import pool.ConnectionPool;
import pool.PoolConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class PoolApp {

    // The database only exists in memory while the program is running.
    private static final String URL = "jdbc:h2:mem:demo;DB_CLOSE_DELAY=-1";

    // A database on another computer needs several round trips to open a
    // connection. This pause simulates them.
    private static final int NETWORK_MILLIS = 20;

    private static final int TASKS = 400;

    public static void main(String[] args) throws SQLException, InterruptedException {

        System.out.println("===== DATABASE CONNECTION POOL =====");

        ConnectionFactory slow = () -> {
            try {
                Thread.sleep(NETWORK_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return DriverManager.getConnection(URL);
        };

        try (Connection connection = DriverManager.getConnection(URL); Statement statement = connection.createStatement()) {
            statement.execute("create table visit (id int auto_increment primary key, page varchar(50))");
        }

        System.out.println("\n" + TASKS + " tasks in 20 threads, each task inserts one row:");
        measure("New connection for each task", slow);

        try (ConnectionPool pool = new ConnectionPool(slow, PoolConfig.ofSize(5), _ -> {
        })) {
            measure("Pool with 5 connections", pool::getConnection);
            System.out.println("  " + pool.statistics());
        }

        showLeak(slow);
    }

    private static void measure(String name, ConnectionFactory source) {

        AtomicInteger errors = new AtomicInteger();
        long start = System.nanoTime();

        try (ExecutorService threads = Executors.newFixedThreadPool(20)) {
            for (int i = 0; i < TASKS; i++) {
                threads.execute(() -> {
                    try (Connection connection = source.open(); Statement statement = connection.createStatement()) {
                        statement.executeUpdate("insert into visit (page) values ('start')");
                    } catch (SQLException e) {
                        errors.incrementAndGet();
                    }
                });
            }
        }

        System.out.printf("  %-30s %5d ms, %d errors%n", name, (System.nanoTime() - start) / 1_000_000, errors.get());
    }

    private static void showLeak(ConnectionFactory source) throws InterruptedException {

        System.out.println("\nA pool with 2 connections and a method that forgets to close them:");

        PoolConfig config = PoolConfig.ofSize(2).withMaxWait(Duration.ofMillis(400))
                .withLeakThreshold(Duration.ofMillis(150));

        try (ConnectionPool pool = new ConnectionPool(source, config, report -> System.out.println(
                "  Warning: borrowed for " + report.millis() + " ms by " + report.threadName() + " at "
                        + report.place()))) {
            for (int i = 1; i <= 3; i++) {
                System.out.println("  Rows: " + countWithoutClosing(pool));
            }
        } catch (SQLException e) {
            System.out.println("  Error: " + e.getMessage());
        }
    }

    // This is wrong on purpose. Correct: try (Connection connection = ...)
    private static int countWithoutClosing(ConnectionPool pool) throws SQLException {
        Connection connection = pool.getConnection();
        ResultSet result = connection.createStatement().executeQuery("select count(*) from visit");
        result.next();
        return result.getInt(1);
    }
}
