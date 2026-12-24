# 052 – Matrix Calculator

A console calculator that works with two matrices, A and B, up to 8x8.

## Features

- Addition, subtraction, matrix multiplication and multiplication by a number
- Transpose, determinant and inverse
- Checks the inverse by multiplying it with the original matrix
- Accepts decimals and fractions such as `1/3`
- Stores the last result in A or B to continue the calculation

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `MatrixCalculatorApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out MatrixCalculatorApp
```

## Example

```
Inverse of A:
  |  3 -1 |
  | -5  2 |

Check, A x inverse:
  | 1 0 |
  | 0 1 |
```

## What I Learned

- Working with two-dimensional arrays
- Recursion: a determinant is calculated from smaller determinants
- Immutable classes and defensive copies
- Handling rounding errors of `double` values
