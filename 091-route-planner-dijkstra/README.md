# 091 – Route Planner with Dijkstra's Algorithm

Finds the shortest, the fastest and the cheapest route between cities.
The cities are invented; you can add your own roads.

## Features

- Three goals: distance, time, or toll plus fuel
- Up to three alternative routes in the correct order
- Shows the map and accepts new roads
- Recognizes cities that are not connected

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `RoutePlannerApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out RoutePlannerApp
```

## Example

```
FASTEST:
  Northport -> Riverton -> Centerville -> Lakeside -> Southbay
  405 km, 3 h 50 min, toll 33.50

CHEAPEST:
  Northport -> Oakfield -> Pinehill -> Centerville -> Stonebridge -> Southbay
  425 km, 7 h 10 min, toll 0.00
```

## What I Learned

- Weighted graphs with an adjacency list
- Dijkstra's algorithm with a priority queue
- Using one algorithm for different goals by exchanging the cost function
- Yen's algorithm for finding alternatives
