# 134 – Sudoku with Dancing Links

Solves Sudokus in a fraction of a millisecond and generates new ones that have exactly one solution.

## Features

- 4x4, 9x9 and 16x16 cells
- Tells if a Sudoku has no, one or several solutions
- Generates easy, medium and hard puzzles
- The same algorithm also solves the N queens problem

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `SudokuApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out SudokuApp
```

## How It Works

A Sudoku is an *exact cover* problem: every cell has exactly one digit, and every row, column and box contains
each digit exactly once. Donald Knuth's Algorithm X chooses the condition with the fewest possibilities, tries
them and goes back if it was wrong.

With *dancing links*, removing something from a list and putting it back needs only two assignments each.

## Difficulty

| Level | Meaning |
|---|---|
| Easy | Half of the cells are given |
| Medium | Few clues, but there is always a place with only one possibility |
| Hard | Sometimes several possibilities must be compared |

## What I Learned

- Translating a problem to another one that has a good algorithm
- Doubly linked lists in arrays and how they can be restored
- Why choosing the smallest column first saves most of the work
- Checking uniqueness by searching for a second solution
