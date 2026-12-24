# 086 – Minesweeper (Swing)

Find all fields without a mine.

## Features

- Beginner (9 x 9, 10 mines), Intermediate (16 x 16, 40 mines) and Expert (30 x 16, 99 mines)
- The first click is always safe and opens an area
- Clicking on a number opens its neighbours when enough flags are set
- Wrong flags are crossed out at the end
- Best time for every level (saved with the Java `Preferences` API)

## Controls

| Mouse | Action |
|---|---|
| Left click | Open a field |
| Right click | Set or remove a flag |
| Left click on a number | Open the neighbours |

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `MinesweeperApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out MinesweeperApp
```

## What I Learned

- Flood fill with a queue instead of recursion
- Handling left and right mouse buttons
- Custom drawing in Swing
- Saving small values with `Preferences`
