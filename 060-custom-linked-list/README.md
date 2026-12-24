# 060 – Custom Linked List

A generic doubly linked list written from scratch, together with a small playlist that uses it.

## Features

- Add, read, replace and remove at both ends or at any position
- Finds positions from the closer end
- Forward and backward iterators that detect changes during a loop
- In-place `reverse` and a stable merge sort
- `equals`, `hashCode` and `toString`

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `PlaylistDemo`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out PlaylistDemo
```

## Example

```
> move 4 1
  1. Old Friends (1:38)
  2. Morning Light (3:35)
  3. Blue River (3:07)
  4. Night Train (4:14)
  4 songs, 12 min 34 s
```

## Complexity

| Operation | Time |
|---|---|
| Add or remove at an end | O(1) |
| Read or insert at a position | O(n) |
| Search | O(n) |
| Sort | O(n log n) |

## What I Learned

- Generics and inner classes
- Keeping `previous` and `next` links correct
- Writing an `Iterator` and using it in a for-each loop
- Why linked lists are good for merging and bad for random access
