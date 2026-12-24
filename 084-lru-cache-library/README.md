# 084 – LRU Cache Library

A small caching library. When the cache is full, it removes the entry that was not used for the longest time.

## Features

- Reading and writing in constant time
- Optional expiry time for entries
- Loader function for missing values
- Listener with the reason of each removal: evicted, expired, removed or replaced
- Statistics with the hit rate
- Can be used by many threads

## Usage

```java
LruCache<String, User> cache = LruCache.<String, User>builder(1000)
        .expireAfterWrite(Duration.ofMinutes(5))
        .build();

User user = cache.get("ada", name -> loadUserFromDatabase(name));
```

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `CacheDemo`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Run the tests with `mvn test`.

## How It Works

```
HashMap:   key -> entry                 finds an entry directly
List:      newest <-> ... <-> oldest    knows which entry to remove
```

## What I Learned

- Combining a hash map with a doubly linked list
- The builder pattern
- Replacing the clock in tests instead of waiting
- Never calling foreign code while holding a lock
