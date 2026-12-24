# 141 – Chess Engine

Play chess against the computer.

## Features

- All rules: castling, en passant, promotion, checkmate, stalemate, 50 moves, repetition and insufficient
  material
- Four levels, White or Black
- Moves can be taken back
- List of moves in the usual notation
- Shows how many positions the computer has checked and how it rates its position

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `ChessApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out ChessApp
```

Click a piece to see its possible moves, then click the target.

## How the Computer Thinks

| Technique | Purpose |
|---|---|
| Alpha-beta pruning | Skips moves that cannot change the result |
| Iterative deepening | Looks 1, 2, 3 ... moves ahead until the time is over |
| Transposition table | Remembers positions that were reached in another way |
| Quiescence search | Continues captures until the position is quiet |
| Killer moves and history | Tries promising moves first |

A position is rated by its pieces and their squares.

## Are the Rules Correct?

The number of possible games after a few moves is known. The move generator finds exactly 4,865,609 positions
after five half-moves from the start, and the correct numbers for five other difficult test positions.

## What I Learned

- Game trees, negamax and alpha-beta pruning
- Making and taking back moves instead of copying the board
- Zobrist hashing
- Testing complex rules with known numbers (perft)
