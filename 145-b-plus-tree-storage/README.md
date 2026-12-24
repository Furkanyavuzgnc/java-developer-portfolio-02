# 145 – B+ Tree Storage

A key-value store in a single file, built like the inside of a real database: pages, a B+ tree and a journal
that protects the data from power failures.

## Usage

```java
try (Storage storage = Storage.open(Path.of("data.db"))) {
    storage.put("ankara", "06");
    storage.commit();
    List<Entry> cities = storage.range("a", "c", 100);
}
```

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `StorageApp`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Try `fill 100000`, then `stats` and `list key5`. The data is stored in `data.db`. Run the tests with `mvn test`.

## How It Works

| Class | Task |
|---|---|
| `Storage` | The public API with texts |
| `BPlusTree` | Finds, adds and removes entries, splits and combines nodes |
| `Node` | Translates between a node and the bytes of a page |
| `Pager` | Reads and writes pages of 4 KB, with cache, free pages and commits |

With 100,000 entries, every value is found by reading only 3 pages.

## What If the Power Fails?

A commit first writes all changed pages to a journal file, then to the data file. When opening the file, a
complete journal is applied again and an incomplete one is ignored. A test stops the program after every single
write operation and checks that the file contains either the old or the new state.

## Limits

Keys have at most 255 bytes and values at most 1,000. Changes stay in memory until the commit. The file never
gets smaller, but free pages are used again.

## What I Learned

- Why databases use trees with many keys per node
- Splitting and combining nodes with entries of different sizes
- Atomic commits with a journal and checksums
- Testing crashes systematically
