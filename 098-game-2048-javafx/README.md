# 098 – 2048 (JavaFX)

Move the tiles with the arrow keys. Two equal tiles become one tile with the double value.
Reach the tile 2048!

## Features

- Sliding, merging and appearing tiles are animated
- Undo for the last 20 moves
- Saves the best score
- The rules are tested with JUnit

## Controls

| Key | Action |
|---|---|
| Arrow keys or W A S D | Move the tiles |
| Ctrl+Z | Take back a move |

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `Launcher`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Run the tests with `mvn test`.

## Structure

The package `logic` knows nothing about JavaFX. After each turn it returns a `MoveResult`:
which tile moved where, which tiles were merged and what is new. The package `ui` only plays this result.

## What I Learned

- Separating game logic and user interface completely
- Writing one algorithm for four directions
- Animations with `TranslateTransition` and `ScaleTransition`
- Testing a game without opening a window
