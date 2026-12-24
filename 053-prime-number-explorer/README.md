# 053 – Prime Number Explorer

A console application that explores prime numbers with the Sieve of Eratosthenes.

## Features

- Lists primes and twin primes
- Checks whether a number is prime and finds its prime factors (up to 100,000,000,000,000)
- Shows how primes become rarer and compares the count with `n / ln(n)`
- Prints the sieve step by step on a small grid
- Measures the sieve against simple trial division

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `PrimeNumberExplorerApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out PrimeNumberExplorerApp
```

## Example

```
Enter a number: 360
360 is NOT prime.
Prime factors: 2^3 x 3^2 x 5
Number of divisors: 24
```

## What I Learned

- The Sieve of Eratosthenes and why it starts from the square of each prime
- Algorithm complexity: `O(n log log n)` for the sieve against about `O(n√n)` for trial division
- Saving memory with `BitSet`
- Avoiding `int` overflow in loops
