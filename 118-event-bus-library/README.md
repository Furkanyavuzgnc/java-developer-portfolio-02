# 118 – Event Bus Library

A small library that lets the parts of a program communicate without knowing each other.

## Usage

```java
class MailService {
    @Subscribe(async = true)
    void onShipped(OrderShipped event) { ... }
}

bus.register(new MailService());
bus.publish(new OrderShipped(42));
```

## Features

- Subscribers are found with annotations and reflection, or added as lambdas
- Events are delivered by type, including interfaces and parent classes
- Priorities and asynchronous subscribers
- Exceptions of one subscriber do not affect the others
- Events that nobody receives are reported as `DeadEvent`
- Events published inside of a subscriber wait until the current one is delivered

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `EventBusDemo`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Run the tests with `mvn test`.

## What I Learned

- Creating annotations and reading them with reflection
- Method handles
- Overridden, private and bridge methods in class hierarchies
- Replacing an immutable list in one step instead of locking every reader
