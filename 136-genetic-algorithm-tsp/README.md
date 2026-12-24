# 136 – Traveling Salesman with a Genetic Algorithm

A salesman wants to visit all cities on the shortest way. The program finds good tours by evolution and draws
every improvement live.

## Features

- Random cities, a circle with a known solution, or own cities by clicking on the map
- Mutation rate can be changed while the evolution is running
- Chart with the length of the best tour
- Comparison with the simple *nearest neighbor* method (orange line)

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `TspApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out TspApp
```

## How It Works

1. Start with 300 random tours
2. **Selection**: of four random tours, the shortest one becomes a parent
3. **Crossover**: a part of the mother, the other cities in the order of the father
4. **Mutation**: turn a part around or move a city
5. The two best tours survive unchanged. Continue with step 2

Try it: set the mutation to 0%. After a short time all tours are the same and nothing improves any more.

## Limits

A genetic algorithm finds good solutions, but cannot prove that they are the best ones. For 100 and more cities
it often stays in a solution that is only almost perfect.

## What I Learned

- Selection, crossover, mutation and elitism
- Operators for permutations: every city must appear exactly once
- Keeping a balance between searching new ways and improving known ones
- Passing immutable snapshots from a working thread to a Swing window
