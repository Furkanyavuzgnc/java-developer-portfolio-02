# 103 – AVL Tree Visualizer

Shows step by step how a balanced search tree repairs itself with rotations.

## Features

- Insert and remove numbers and watch every rotation
- The balance is written above each node; nodes out of balance turn red
- Nodes glide to their new places
- The example with sorted numbers shows why balancing is important

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `AvlVisualizerApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out AvlVisualizerApp
```

## The Four Cases

| Balance of the node | Balance of the higher child | Repair |
|---|---|---|
| +2 | 0 or +1 | rotate right |
| +2 | -1 | rotate the child left, then rotate right |
| -2 | 0 or -1 | rotate left |
| -2 | +1 | rotate the child right, then rotate left |

The height always stays close to log2(n), so searching is fast even for sorted input.

## What I Learned

- Balance factors and rotations
- Removing a node with two children
- Immutable nodes: every step keeps an old version of the tree for free
- Separating a calculation from its animation
