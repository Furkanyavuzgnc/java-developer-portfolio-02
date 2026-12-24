# 089 – Maze Generator and Solver

Creates random mazes and shows step by step how search algorithms find the way out.

## Generators

| Algorithm | Result |
|---|---|
| Backtracker | long corridors |
| Kruskal | many short dead ends |

"Several ways" removes some extra walls. Without it there is only one path, and all solvers return the same one.

## Solvers

| Algorithm | Waiting cells | Shortest path |
|---|---|---|
| Breadth-first search | queue | always |
| Depth-first search | stack | not always |
| A* | priority queue with an estimate | always, and usually with fewer visited cells |

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `MazeApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out MazeApp
```

Try all three solvers on the same maze and compare the numbers at the bottom of the window.

## What I Learned

- A maze is a graph, and its walls are missing edges
- Replacing recursion with a stack
- The disjoint set data structure (union-find)
- How an estimate makes a search faster without losing the shortest path
