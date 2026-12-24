# 076 – Snake Game (Swing)

The classic snake game with levels, walls and a high score table.

## Features

- Eight levels: every five pieces of food the game becomes faster and a new wall appears
- Food is worth more in higher levels
- Remembers quick key presses, so fast turns are not lost
- Saves the five best scores in `snake-scores.txt`

## Controls

| Key | Action |
|---|---|
| Arrow keys or W A S D | Change the direction |
| Space | Start, pause, play again |

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `SnakeGameApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out SnakeGameApp
```

## What I Learned

- A game loop with a Swing `Timer`
- Key bindings instead of key listeners
- Using a deque for the body and a set for fast collision checks
- Keeping the rules (`snake`) independent from the graphics (`ui`)
