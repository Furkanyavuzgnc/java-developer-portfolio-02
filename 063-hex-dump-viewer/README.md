# 063 – Hex Dump Viewer

A console viewer that shows any file as hex values and readable characters.

## Features

- Pages through files of any size without loading them completely
- Recognizes file types by their signature (PNG, PDF, ZIP, Java class and more)
- Searches for text or bytes and extracts readable text
- Finds the first difference between two files

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `HexDumpViewerApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out HexDumpViewerApp
```

You can also pass a file: `java -cp out HexDumpViewerApp README.md`

## Example

```
> open out/HexDumpViewerApp.class
Type: Java class file
00000000  CA FE BA BE 00 00 00 45  01 5B 0A 00 02 00 03 07  |.......E.[......|
```

## What I Learned

- Byte streams, `RandomAccessFile` and reading data in pieces
- Why Java bytes are signed and how masks help
- File signatures (magic numbers)
- Searching a stream with a ring buffer
