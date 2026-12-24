# 119 – String Search Benchmark

Four classic algorithms search for a pattern in a text and are compared with `String.indexOf`.

## Algorithms

`n` is the length of the text and `m` the length of the pattern.

| Algorithm | Idea | Worst case |
|---|---|---|
| Naive | Compare at every position | n · m |
| Knuth-Morris-Pratt | Never go back in the text | n + m |
| Boyer-Moore | Compare from right to left and jump | n · m (seldom) |
| Rabin-Karp | Compare hash values | n · m (very seldom) |

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `StringSearchApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out StringSearchApp
```

## Example Results

Median in milliseconds for one million characters on one computer. Other computers have other results.

| Text | Naive | KMP | Boyer-Moore | Rabin-Karp | indexOf |
|---|---|---|---|---|---|
| Words, short pattern | 3.2 | 4.9 | 3.0 | 8.3 | 0.5 |
| Words, long pattern | 2.9 | 4.1 | 0.4 | 7.8 | 0.5 |
| Four letters, 12 characters | 5.2 | 6.9 | 2.2 | 7.8 | 1.4 |
| Four letters, 200 characters | 5.2 | 6.9 | 1.2 | 7.8 | 1.4 |
| Only a, matches everywhere | 458.8 | 9.3 | 409.2 | 18.5 | 28.0 |
| Only a, pattern with b at the end | 454.6 | 9.2 | 4.1 | 7.7 | 24.6 |

## What I Learned

- How each algorithm uses information from previous comparisons
- Rolling hash values
- Good algorithms are not always faster: the simple search is excellent for normal text
- Warm-up, median and other basics of measuring Java code
