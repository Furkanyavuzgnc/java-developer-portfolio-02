# 071 – Duplicate File Finder

Finds files with identical content in a folder and all of its subfolders.

## Features

- Compares files in three stages, so that only few files are read completely
- Shows the wasted space and sorts the groups by it
- Skips folders without permission instead of stopping
- Never deletes or changes any file
- `demo` creates a small example folder

## How It Works

1. **Size** – files with a unique size cannot have a duplicate.
2. **Beginning** – the first 4 KB are compared with SHA-256.
3. **Content** – only the remaining candidates are read completely.

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `DuplicateFileFinderApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out DuplicateFileFinderApp
```

## Example

```
Group 1: 3 files with 48.8 KB each
  backup\beach-copy.jpg
  backup\IMG_0042.jpg
  photos\2024\beach.jpg
```

## What I Learned

- Walking through folders with `Files.walkFileTree`
- Calculating SHA-256 with `MessageDigest` in blocks
- Avoiding slow work by checking cheap conditions first
