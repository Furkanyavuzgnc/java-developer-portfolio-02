# 142 – Actor Model Library

Concurrency without locks: actors own their data and communicate only with messages. If an actor crashes, its
parent decides what happens. Akka and the language Erlang work in the same way.

## Usage

```java
ActorRef<Command> counter = system.spawn("counter", Counter::new,
        Supervision.restart(3, Duration.ofMinutes(1)));

counter.tell(new Add(5));
int sum = counter.<Integer>ask(Get::new, Duration.ofSeconds(1)).join();
```

## Features

- Typed messages, checked by the compiler
- Supervision: resume, restart, stop or escalate, with a limit for restarts
- Parents and children: a parent stops after its children
- Watching other actors, delayed messages, questions with a timeout
- Messages for stopped actors are reported as dead letters
- 50,000 actors share a few threads

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `WordCountApp`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

The example counts words. One line is damaged and crashes a worker, but all other lines are counted. Run the
tests with `mvn test`.

## Limits

An actor must not block its thread, for example with `Thread.sleep`. The message that caused a crash is lost.
Mailboxes have no maximum size.

## What I Learned

- Isolating data instead of protecting it with locks
- How one atomic flag guarantees that only one thread works for an actor
- "Let it crash": separating normal work from the handling of errors
- State machines for starting, restarting and stopping
