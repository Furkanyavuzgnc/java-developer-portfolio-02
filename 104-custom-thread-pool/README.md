# 104 – Custom Thread Pool

A thread pool that is built only with `synchronized`, `wait` and `notifyAll`.
Java has better pools, but writing one shows how they work.

## Features

- Core threads that stay and extra threads that end after some idle time
- A bounded queue with three policies for overload: block, reject, or let the caller do the work
- Results, exceptions, timeouts and cancellation with a small `Task` class
- Graceful shutdown (`shutdown`) and fast shutdown (`shutdownNow`)

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `PoolDemo`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Run the tests with `mvn test`.

## Where a New Task Goes

```
free core thread?  -> start it
space in queue?    -> wait there
extra thread?      -> start it
otherwise          -> policy: BLOCK, REJECT or CALLER_RUNS
```

## What I Learned

- Waiting for a condition in a loop
- The life cycle of worker threads
- Why a task must not run while a lock is held
- Finding race conditions with stress tests
