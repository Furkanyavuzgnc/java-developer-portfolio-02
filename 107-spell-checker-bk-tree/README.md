# 107 – Spell Checker with a BK-Tree

Finds unknown words in a sentence or file and suggests similar words.

```
Line 1, column 3: beleive -> believe, receive
Line 2, column 61: resturant -> restaurant
```

## Features

- Suggestions sorted by the number of typing mistakes
- Swapped letters count as one mistake
- Upper and lower case are kept in the suggestions
- Shows how many words the BK-tree had to compare

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `SpellCheckerApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out SpellCheckerApp
```

The included dictionary is small, so many correct words are reported as unknown.
Use a larger list with one word per line: `java -cp out SpellCheckerApp <file>`.

## How the BK-Tree Works

Every child is stored under its distance to the parent. If the searched word has the distance 5
to a node and 2 mistakes are allowed, only the children 3 to 7 can contain results.
This works because the Levenshtein distance is a real metric (triangle inequality).

## What I Learned

- Calculating the Levenshtein distance with dynamic programming
- Searching in a metric space
- Why the distance with swapped letters is not suitable for the tree itself
- Finding words and their positions with regular expressions
