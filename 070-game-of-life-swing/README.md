# 070 – Game of Life (Swing)

An animated version of Conway's Game of Life with an editable grid.

## Features

- Draw or erase cells with the mouse, even while the game is running
- Start, pause, single step, speed control and random grids
- Six famous patterns, including the Gosper glider gun
- Cells change their color as they get older
- The edges of the grid are connected

## Rules

1. A living cell with two or three neighbors survives.
2. A dead cell with exactly three neighbors is born.
3. All other cells die or stay dead.

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `GameOfLifeApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out GameOfLifeApp
```

## What I Learned

- Custom painting with `paintComponent`
- Animation with a Swing `Timer` and the event dispatch thread
- Mouse events for drawing by dragging
- Keeping game logic (`life`) separate from the window (`ui`)
