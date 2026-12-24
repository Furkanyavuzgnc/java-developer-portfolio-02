# 083 – Supermarket Queue Simulation

How many checkouts does a supermarket need? This discrete event simulation gives the answer
by repeating a random day 200 times.

## Features

- Compares different numbers of checkouts and three queue policies
- Measures the average wait, the 95% limit, the longest queue and how busy the checkouts are
- Finds the smallest number of checkouts for an acceptable waiting time
- Fixed seeds, so every comparison uses the same customers

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `QueueSimulationApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out QueueSimulationApp
```

## How It Works

The clock does not count seconds. All future events (arrivals and finished customers) wait in a
priority queue, and the simulation always jumps to the next one.

## What I Learned

- Building a discrete event simulation
- Random arrivals with the exponential distribution
- Why waiting times explode when the load comes close to 100%
- Why one common queue is fairer than many separate queues
- Repeating experiments to get reliable averages
