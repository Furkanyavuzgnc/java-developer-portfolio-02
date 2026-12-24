# 101 – Huffman File Compressor

Compresses files without losing information. Frequent bytes get short codes, rare bytes get long ones.

## Features

- Compresses and restores any kind of file
- Reads the file as a stream, so large files need little memory
- A checksum detects damaged files
- Shows the codes for a text of your choice

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `HuffmanCompressorApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out HuffmanCompressorApp
```

## Example

```
Text: abracadabra

Letter  Count  Code
'a'        5  0
'b'        2  100
'c'        1  101
'd'        1  110
'r'        2  111
The text needs 23 bits instead of 88.
```

Plain text usually shrinks to about 60%. Photos, videos and ZIP files are already compressed.

## What I Learned

- Building a Huffman tree with a priority queue
- Writing and reading single bits
- Canonical codes: saving only the code lengths instead of the tree
- Designing a small binary file format with a header and a checksum
