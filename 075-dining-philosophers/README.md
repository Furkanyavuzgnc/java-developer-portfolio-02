# 075 – Dining Philosophers

Five philosophers share five forks, but each of them needs two forks to eat.
This classic problem shows how a deadlock happens and how it can be avoided.

## Features

- A naive strategy that really ends in a deadlock
- A watchdog that detects the deadlock and shows who holds which fork
- Three correct strategies and a comparison table

## Strategies

| Strategy | Idea |
|---|---|
| Naive | Everybody takes the left fork first: circular waiting is possible |
| Ordered forks | The fork with the smaller number is always first, so there is no circle |
| Waiter | A semaphore lets only four philosophers take forks at the same time |
| Timeout | `tryLock` gives up after a short time and tries again later |

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `DiningPhilosophersApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out DiningPhilosophersApp
```

## Example

```
DEADLOCK! Nobody can eat anymore:
  Fork 0 is held by Philosopher 1
  Fork 1 is held by Philosopher 2
  ...
```

## What I Learned

- `ReentrantLock` with `lockInterruptibly` and `tryLock`
- `Semaphore` for limiting access
- The four conditions of a deadlock, especially circular wait
- Livelocks and why random breaks help
- Releasing locks in `finally` blocks
