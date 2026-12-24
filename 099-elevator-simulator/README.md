# 099 – Elevator Simulator

Several elevators share the calls of a building. Which elevator should answer which call?

## Features

- Elevators serve all stops in one direction before they turn around (LOOK algorithm)
- Three strategies for distributing calls: round robin, nearest elevator, shortest estimated time
- Morning, normal and evening traffic
- A simple live view and two comparison tables

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `ElevatorSimulatorApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out ElevatorSimulatorApp
```

## Live View

```
Second 21
 3   .    [2]^   waiting: v
 2   .     .     waiting:
 1  |1|v   .     waiting: ^^
```

`[2]^` is an elevator that moves up with two passengers. `|1|v` has an open door.

## What I Learned

- Scheduling with the LOOK algorithm, which is also used for hard disks
- Comparing strategies with the same random passengers
- Keeping the state changes of many objects consistent
- Finding a good estimate instead of a perfect solution
