# 150 – Raft Consensus Simulator

How do five servers agree on the same data if messages get lost and servers crash? The Raft algorithm solves this
problem, and databases like etcd and CockroachDB use it. Here you can watch it and cause trouble.

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `RaftApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out RaftApp
```

- Click a server to crash it, and click it again to restart it
- Isolate the leader and send commands: they never become final, and a new leader is elected
- Heal the network and watch how the old leader replaces its wrong entries

Colors in the logs show the term (election period). Entries with a dark border are final.

## Chaos Test

`ChaosApp` simulates 2,000 worlds with random crashes, network splits and lost messages, and checks after every
single event:

- There is never more than one leader per term
- Two servers never have different final entries at the same place
- A new leader has all entries that became final before
- After the end of the trouble, all servers are equal and accept new commands

It also runs servers with a deliberate mistake (they forget their vote in a crash) to show that the checks find it.

## Raft in Short

1. **Election:** a server that hears nothing from a leader asks for votes and needs a majority
2. **Replication:** the leader sends every command to all others
3. **Commit:** a command is final when a majority has stored it

With 5 servers, 2 can fail.

## Limits

The logs are never shortened (Raft uses snapshots for this), and servers cannot be added while running. A client
that gets no answer does not know whether its command was executed.

## What I Learned

- Consensus with majorities, terms and replicated logs
- Deterministic simulation: the same seed gives the same story
- Checking promises after every step instead of testing single examples
- Separating the rules from time, network and threads
