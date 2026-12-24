# 051 – Roman Numeral Converter

A console application that converts numbers (1–3999) to Roman numerals and back.

## Features

- Number → Roman numeral, with every step of the conversion
- Roman numeral → number, with clear messages for invalid numerals such as `IIII`, `VV` or `IC`
- Conversion table for a range of numbers
- Addition of two Roman numerals

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `RomanNumeralConverterApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out RomanNumeralConverterApp
```

## Example

```
Enter a number (1-3999): 1994

Steps:
  take M  (1000), remaining: 994
  take CM ( 900), remaining: 94
  take XC (  90), remaining: 4
  take IV (   4), remaining: 0
Result: 1994 = MCMXCIV
```

## What I Learned

- Using a `LinkedHashMap` when the order of entries matters
- Greedy algorithms
- Validating input by comparing it with its standard form
- Why `toUpperCase(Locale.ROOT)` is safer than `toUpperCase()`
