# 121 – Bloom Filter Library

A set that needs only about 10 bits per value, no matter how large the values are.

- "No" is always correct
- "Yes" is wrong with a small probability that you can choose

## Usage

```java
BloomFilter<String> filter = BloomFilter.create(Funnel.strings(), 1_000_000, 0.01);
filter.add("anna");
filter.mightContain("anna");   // true
filter.mightContain("ben");    // probably false
```

## Features

- Calculates the best size for the expected number of values
- Can be used by several threads without locks
- Merging, saving and loading
- Estimates the number of values and the current error rate

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `BloomFilterDemo`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Run the tests with `mvn test`.

## Limits

Values cannot be listed or removed. If many more values than expected are added,
the filter still never forgets one, but there are more wrong "yes" answers.

## What I Learned

- The mathematics behind probabilistic data structures
- Implementing a well-known hash function and checking it with reference values
- Atomic operations on bits
- Testing probabilities with a tolerance
