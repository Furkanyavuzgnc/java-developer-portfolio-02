# 073 – Hospital Triage with a Binary Heap

An emergency room simulation in which a hand-written binary heap decides who is treated next.

> This is a data structure exercise with invented names, not a medical tool.

## Features

- Five triage levels with maximum waiting times
- Critical patients come first, all others are sorted by their deadline
- Levels can change while a patient is waiting
- Shows the queue and the internal tree of the heap

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `HospitalTriageApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out HospitalTriageApp
```

## Heap Operations

| Operation | Time |
|---|---|
| Look at the next patient | O(1) |
| Add, treat, change or remove | O(log n) |

A position map stores the index of every patient. Without it, changing a patient would need an O(n) search.

## What I Learned

- Storing a tree in a list
- Moving elements up and down to keep the heap order
- Building an order from several `Comparator` steps
- Preventing starvation with deadlines
