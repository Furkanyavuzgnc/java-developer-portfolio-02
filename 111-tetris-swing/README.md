# 111 – Tetris

The classic falling blocks with modern comfort features.

## Features

- Shadow that shows where the piece will land
- Preview of the next three pieces
- One piece can be put aside (hold)
- Pieces are pushed away from walls when they turn
- All seven pieces come in mixed groups, so no piece is missing for a long time
- Automatic pause when the window loses the focus

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `TetrisApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out TetrisApp
```

## Controls

| Key | Action |
|---|---|
| Left / Right | Move |
| Up / Z | Turn right / left |
| Down | One step down (+1 point) |
| Space | Drop (+2 points for each row) |
| C | Hold |
| P | Pause |

## Points

1, 2, 3 or 4 lines at once give 100, 300, 500 or 800 points, multiplied by the level.
Every ten lines the level rises and the game gets faster.

## What I Learned

- Rotating shapes in a grid
- Removing full lines in a single pass
- Separating the rules from the drawing
- Key bindings and a timer with changing speed
