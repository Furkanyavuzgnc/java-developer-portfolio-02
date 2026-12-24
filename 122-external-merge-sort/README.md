# 122 – External Merge Sort

Sorts text files that are much larger than the available memory.

## How It Works

1. Read a part of the file, sort it in the memory and save it as a *run*
2. Open all runs and always write the smallest of their current lines
3. If there are too many runs, merge groups of them in several rounds

```
file -> [run 1] [run 2] [run 3] ... -> merge -> sorted file
```

## Features

- Sort by text or number, reverse, without case and without repeated lines
- The memory limit and the number of open files can be chosen
- Stable: equal lines keep their order
- Source and target can be the same file; the target is only replaced at the end

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `ExternalSortApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out ExternalSortApp
```

Without arguments a small example runs. Try a large file with little memory:

```
java -cp out ExternalSortApp --create data/big.txt 20
java -Xmx128m -cp out ExternalSortApp -n -m 32 data/big.txt data/big-sorted.txt
```

About twice the size of the file is needed as free space on the disk.

## What I Learned

- Splitting a problem that does not fit into the memory
- Merging many sorted sources with a `PriorityQueue`
- Estimating the memory of objects
- Cleaning up temporary files, also after errors
