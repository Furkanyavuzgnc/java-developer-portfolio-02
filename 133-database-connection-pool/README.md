# 133 – Database Connection Pool

Opening a database connection is slow. This pool keeps connections open and lends them to the threads that
need one.

## Usage

```java
ConnectionPool pool = new ConnectionPool(() -> DriverManager.getConnection(url),
        PoolConfig.ofSize(10), report -> System.out.println("Not closed: " + report.place()));

try (Connection connection = pool.getConnection()) {
    // close() returns the connection to the pool
}
```

## Features

- Implements the standard interface `DataSource`
- Limited number of connections, threads wait in a fair order and get an error after a timeout
- Finds connections that were never closed and names the line of code
- Removes all traces of the last user: open transactions, statements and settings
- Replaces broken and very old connections

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `PoolApp`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

The program compares the pool with a new connection for each task (400 tasks, 20 threads, 20 ms to open a
connection): about 450 ms without and 60 ms with a pool of only 5 connections.

Run the tests with `mvn test`. An H2 database in memory is used, so nothing must be installed.

## What I Learned

- Dynamic proxies: one method instead of more than 50
- `Semaphore` to limit a resource, and why every permit must be released
- Why each user needs an own proxy: an old reference must not reach the connection of somebody else
- Finding leaks with stack traces
