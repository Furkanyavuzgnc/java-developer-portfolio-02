# 085 – Virtual File System

A file system that exists only in memory, together with a small Linux-like shell.
Your real files are never touched.

## Features

- Commands: `cd`, `ls`, `tree`, `mkdir -p`, `touch`, `echo >`, `cat`, `mv`, `cp`, `rm -r`, `find`, `grep`, `du`
- Absolute and relative paths with `.` and `..`
- Names with spaces in quotes
- Protection against moving a directory into itself

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `VirtualFileSystemApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out VirtualFileSystemApp
```

## Example

```
/home $ tree
/home
|-- projects/
|   `-- java/
|       `-- Hello.java (16)
`-- todo.txt (9)
/home $ find *.java
/home/projects/java/Hello.java
```

## The Composite Pattern

```
Node (sealed)
 |-- TextFile     has a size
 `-- Directory    its size is the sum of its children, which are Nodes again
```

## What I Learned

- The Composite pattern with recursive operations
- Sealed classes and pattern matching in `switch`
- Resolving paths step by step
- Splitting a command line with quotes
