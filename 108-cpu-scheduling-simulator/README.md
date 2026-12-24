# 108 – CPU Scheduling Simulator

Simulates how an operating system divides one CPU between several processes and compares six strategies.

```
Shortest Remaining Time
P1       |#.........#######         |
P2       | ####                     |
P3       |  ...............#########|
P4       |   ..#####                |
```

## Schedulers

| Scheduler | Idea |
|---|---|
| First Come First Served | The order of arrival |
| Shortest Job First | The shortest process first, without interruption |
| Shortest Remaining Time | Like above, but new processes can interrupt |
| Round Robin | Everybody gets a small slice of time |
| Priority | The most important process first |
| Priority with aging | Waiting processes become more important |

## Features

- Gantt chart in the console
- Waiting, response and turnaround time, CPU utilization and context switches
- Random processes or a text file (`data/processes.txt`)

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `SchedulingSimulatorApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out SchedulingSimulatorApp
```

## What I Learned

- The strategy pattern: the simulation is the same for all schedulers
- Event-driven simulation: jumping to the next interesting moment
- Why the best average waiting time is not the best response time
- Starvation and aging

The simulation ignores the time that a real context switch costs.
