# 131 – Concurrent Skip List

A sorted map that many threads can read and change at the same time, without a single lock.

```
level 2:  head ------------------> 30 ------------------> end
level 1:  head ------> 10 -------> 30 ------> 50 -------> end
level 0:  head -> 5 -> 10 -> 20 -> 30 -> 40 -> 50 -> 60 -> end
```

## Features

- `get`, `put`, `putIfAbsent`, `remove`, `ceilingEntry`, `pollFirst` and sorted ranges
- About log(n) steps for each operation, because high levels skip many elements
- Readers never wait
- Benchmark against the skip list of the JDK and a synchronized `TreeMap`

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `SkipListApp`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Run the tests with `mvn test`.

## Example Results

Million operations per second (80% get, 10% put, 10% remove) on a processor with 8 threads:

| Threads | This skip list | JDK skip list | synchronized TreeMap |
|---|---|---|---|
| 1 | 1.1 | 2.6 | 3.4 |
| 2 | 1.7 | 4.8 | 3.1 |
| 4 | 1.9 | 8.1 | 3.0 |
| 8 | 4.2 | 14.8 | 3.1 |

The `TreeMap` with one lock is the fastest for a single thread, but does not profit from more threads. The
skip list of the JDK is several times faster than mine, because it creates fewer objects for each search.

## How Removing Works Without Locks

1. The value is set to `null`: the key does not exist any more
2. The references of the node are marked, so nothing can be inserted behind it
3. The previous node skips it. Every thread that passes by helps with this step

## What I Learned

- Compare-and-set instead of locks, and what to do when it fails
- Why removing from a linked list needs a mark (`AtomicMarkableReference`)
- Random heights as a simple replacement for balanced trees
- Testing concurrent code: every thread checks what it knows for certain
