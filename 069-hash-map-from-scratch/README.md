# 069 – Hash Map from Scratch

A generic hash map without any class from `java.util` for storing the data.

## Features

- `put`, `get`, `remove`, `merge`, `containsKey` and iteration
- Collisions are handled with chains
- Grows at 75 % load and shrinks at 20 % load
- Accepts `null` as a key
- Draws its buckets and reports statistics

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `HashMapDemo`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out HashMapDemo
```

## Example

```
> collisions
Good hashCode:     2.31 ms
  5000 entries, 5000 of 8192 buckets used, load 0.61, longest chain 1, resized 9 times
Bad hashCode :    58.12 ms
  5000 entries, 1 of 8192 buckets used, load 0.61, longest chain 5000, resized 9 times
```

The times depend on your computer.

## What I Learned

- How a hash code selects a bucket
- Why the capacity is a power of two
- Load factor and resizing: `put` is O(1) on average
- Why a bad `hashCode` turns a fast map into a slow list
