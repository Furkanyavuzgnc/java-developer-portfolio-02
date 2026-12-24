# 087 – Access Log Analyzer

Analyzes log files of web servers such as Apache and nginx. The file is read line by line,
so even files with many gigabytes need only little memory.

## Features

- Supports the "common" and the "combined" log format, also as `.gz`
- Popular pages, active addresses, missing pages, status codes and requests by hour
- Warns about many failed logins and too many requests in one minute
- Counts damaged lines instead of stopping
- Creates an example log when no file is given

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `AccessLogAnalyzerApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out AccessLogAnalyzerApp
```

Analyze your own file with `java -cp out AccessLogAnalyzerApp access.log`.

## What I Learned

- Processing large files lazily with streams
- Regular expressions with named groups and comments
- Parsing dates independent of the language of the computer
- Keeping only counters in memory
