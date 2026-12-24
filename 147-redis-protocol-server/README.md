# 147 – Redis Protocol Server

A small in-memory database that speaks the protocol of Redis. One thread serves all clients, and the data survives
a restart.

## Features

- 46 commands for texts, lists, hashes, sets, expiry times, transactions and messages
- Handles many clients with a single thread (`Selector`)
- Pipelining: clients can send many commands without waiting
- Stores all changes in a file and shortens it automatically

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `RedisServerApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out RedisServerApp
```

Then start `RedisClientApp` in a second window. It also has a `benchmark` command. The protocol is the one of
Redis (RESP 2), so libraries for Redis can be used too, but this was not tested with them.

## Commands

| Group | Commands |
|---|---|
| Texts | `SET` (`NX`, `XX`, `EX`, `PX`, `PXAT`, `KEEPTTL`), `GET`, `MSET`, `MGET`, `APPEND`, `STRLEN`, `INCR`, `DECR`, `INCRBY` |
| Keys | `DEL`, `EXISTS`, `TYPE`, `KEYS`, `DBSIZE`, `FLUSHALL`, `EXPIRE`, `PEXPIRE`, `PEXPIREAT`, `TTL`, `PTTL`, `PERSIST` |
| Lists | `LPUSH`, `RPUSH`, `LPOP`, `RPOP`, `LRANGE`, `LLEN` |
| Hashes | `HSET`, `HGET`, `HGETALL`, `HDEL`, `HLEN` |
| Sets | `SADD`, `SREM`, `SMEMBERS`, `SISMEMBER`, `SCARD` |
| Transactions | `MULTI`, `EXEC`, `DISCARD` |
| Messages | `SUBSCRIBE`, `UNSUBSCRIBE`, `PUBLISH` |
| Other | `PING`, `ECHO`, `QUIT` |

## How Safe Is the Data?

Every change is written to `appendonly.aof` before the client gets its answer, so a crash of the program loses
nothing. The data is forced to the disk once per second, so a power failure can lose the last second. An
incomplete command or transaction at the end of the file is removed when loading.

## What I Learned

- Non-blocking input and output with a `Selector`
- Reading a protocol when messages arrive in pieces
- Append-only persistence and how it handles crashes
- Why one thread can be faster than many
