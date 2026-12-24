# 066 – Dice Probability Simulator

Rolls virtual dice a million times and compares the results with exact probabilities.

## Features

- Dice notation: `2d6`, `d20+5` or `4d6k3` (keep the best three)
- Histogram with simulated and exact values
- Chance of reaching a target number
- Shows how the error shrinks with more rolls

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `DiceSimulatorApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out DiceSimulatorApp
```

## Example

```
Dice (for example 2d6, d20+5, 4d6k3): 2d6
Total  Simulated     Exact
    2     2.774%    2.778%  #######
    3     5.562%    5.556%  #############
```

## What I Learned

- The Monte Carlo method and the law of large numbers
- Calculating exact probabilities with dynamic programming
- Mean and standard deviation
- Reading a notation with regular expression groups
