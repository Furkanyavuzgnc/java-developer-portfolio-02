# 058 – Recipe Stream Explorer

A console application that searches and summarizes a recipe collection with Java streams.

## Features

- Combines optional filters: category, time, calories, wanted and unwanted ingredients
- "What can I cook?" sorts recipes by the number of missing ingredients
- Groups recipes by category and by time
- Shows popular ingredients and calorie statistics

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `RecipeStreamExplorerApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out RecipeStreamExplorerApp
```

## Example

```
What do you have (with commas): egg, pepper, onion, oil, salt
Vegetable Omelette   you have everything!
Menemen              missing: tomato
```

## What I Learned

- `filter`, `map`, `flatMap`, `sorted`, `limit` and `toList`
- Collectors: `groupingBy`, `partitioningBy`, `mapping` and `counting`
- Building one condition from several `Predicate` objects
- Comparators with `thenComparing` and safe results with `Optional`
