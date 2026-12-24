# 144 – Spreadsheet with a Formula Engine

A small spreadsheet: 26 columns, 200 rows and formulas that are updated immediately.

## Features

- Formulas with cells, ranges and 18 functions
- If a cell changes, only the cells that depend on it are calculated again
- Finds cycles, for example `A1: =B1` and `B1: =A1`
- Copying formulas with relative and fixed (`$`) references
- Undo, redo, opening and saving CSV files

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `SpreadsheetApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out SpreadsheetApp
```

## Examples

| Formula | Meaning |
|---|---|
| `=(A1+B1)*2^3` | Calculating |
| `=SUM(A1:B5, 10)` | Also `AVERAGE`, `MIN`, `MAX`, `COUNT` |
| `=IF(A1>10, "large", "small")` | Also `AND`, `OR`, `NOT`, `IFERROR` |
| `=COUNTIF(A1:A9, ">10")` | Also `SUMIF` |
| `=VLOOKUP("bread", A1:C9, 3)` | Exact search in a table |
| `=ROUND(A1, 2)&" euros"` | Also `ABS`, `SQRT`, `LEN`, `UPPER`, `LOWER` |

Copy with Ctrl+C and Ctrl+V. If one cell is copied, it fills the complete selection. An error like `#DIV/0!`
shows an explanation when the mouse is over the cell.

## How It Works

1. The lexer splits the text into tokens
2. The parser builds a tree that respects the precedence of the operators
3. The tree tells which cells are needed. This gives a graph of dependencies
4. After a change, a topological sort finds the right order for the calculation

## What I Learned

- Lexer, recursive descent parser and syntax tree
- Topological sorting with Kahn's algorithm
- Incremental calculation
- A `JTable` with different values for showing and editing
