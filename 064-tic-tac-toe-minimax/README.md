# 064 – Tic-Tac-Toe with Minimax

Tic-tac-toe against a computer that cannot be beaten.

## Features

- The computer examines every possible continuation with the minimax algorithm
- Prefers quick wins and delays losses
- `hint` shows whether each move leads to a win, a draw or a loss
- Counts the score over several rounds, the starting side changes

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `TicTacToeApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out TicTacToeApp
```

## How Minimax Works

1. Try every free cell and continue recursively until the game ends.
2. A finished game gets a score: win, draw or loss.
3. The computer takes the highest score, the human is expected to choose the lowest one.

## What I Learned

- Recursion over a game tree
- Trying a move and taking it back (backtracking)
- Separating the rules, the computer player and the user interface
