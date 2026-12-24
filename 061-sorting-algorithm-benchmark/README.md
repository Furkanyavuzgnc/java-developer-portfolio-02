# 061 – Sorting Algorithm Benchmark

Eight sorting algorithms written from scratch race against each other on five kinds of data.

## Features

- Bubble, selection, insertion, shell, merge, quick, heap and radix sort
- Random, sorted, reversed, nearly sorted and repeating data
- Warm-up and median of five rounds for fair results
- Every result is checked for correctness

## Structure

- `sorting` – the `SortAlgorithm` interface and the eight algorithms
- `benchmark` – data patterns and time measurement

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `SortingBenchmarkApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out SortingBenchmarkApp
```

## Things to Notice

- Insertion sort is slow for random data but very fast for nearly sorted data.
- Quick sort handles repeated values well because of its three-way partition.
- Radix sort never compares two values, so it can be faster than `O(n log n)`.

The times depend on your computer.

## What I Learned

- How eight sorting algorithms work and when each one is useful
- Big-O notation compared with real measurements
- Why Java code needs a warm-up before it is measured
- Enums with abstract methods
