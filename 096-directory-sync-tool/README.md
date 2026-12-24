# 096 – Directory Sync Tool

Makes a target folder equal to a source folder. It always shows a plan first and asks before changing anything.

## Features

- Copies new files and updates changed ones
- `--delete` also removes files that do not exist in the source
- `--content` compares the content instead of size and time
- Warns when the target file is newer than the source file
- Files are replaced only after they have been copied completely
- The source folder is never changed

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `DirectorySyncApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out DirectorySyncApp
```

Without arguments the program uses two example folders in the temporary directory. For your own folders:

```
java -cp out DirectorySyncApp [--delete] [--content] <source> <target>
```

> `--delete` removes files permanently, not into the recycle bin. Read the plan carefully.

## Example

```
Plan (nothing has been changed yet):
  [delete] old\draft.txt
  [folder] photos\2025
  [update] notes.txt (24 bytes)
  [update] report.txt (6 bytes)  WARNING: the target file is newer!
```

## What I Learned

- Walking through folders with `FileVisitor`
- Separating planning from execution, which makes a preview possible
- Safe file replacement with a temporary file
- Thinking about dangerous cases: links, nested folders and unreadable files
