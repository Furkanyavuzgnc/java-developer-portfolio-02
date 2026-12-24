# 054 – Number Base Inspector

A console tool that converts numbers between bases and shows the bits behind them.

## Features

- Converts numbers of any length between bases 2 and 36 and shows each division
- Shows two's complement bits in 8, 16, 32 and 64 bits, including overflow
- Demonstrates `&`, `|`, `^`, `~`, `<<`, `>>` and `>>>`
- Splits `float` and `double` values into sign, exponent and fraction

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `NumberBaseInspectorApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out NumberBaseInspectorApp
```

## Example

```
Enter a decimal number: 0.1

float:
  sign     : 0 (positive)
  exponent : 01111011 (123 - 127 = 2^-4)
  fraction : 10011001100110011001101
  stored as: 0.100000001490116119384765625
```

## What I Learned

- How negative numbers are stored with two's complement
- Why `0.1` cannot be stored exactly
- Reading single bits with shifts and masks
- The difference between `>>` and `>>>`
