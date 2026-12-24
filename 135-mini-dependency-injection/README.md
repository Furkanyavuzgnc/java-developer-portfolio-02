# 135 – Mini Dependency Injection

A small container that creates objects and connects them, similar to the core of Spring.

## Usage

```java
@Component
public class OrderService {
    public OrderService(OrderRepository repository, List<Notifier> notifiers) { ... }
}

try (Container container = Container.scan("shop")) {
    container.get(OrderService.class).order(...);
}
```

## Features

| Feature | Meaning |
|---|---|
| `@Component` | One shared object of this class |
| `@Prototype` | A new object each time |
| `@Provides` | The result of a method becomes a component |
| `@Named`, `@Primary` | Choose between several components of a type |
| `List<T>` | All components of a type |
| `Provider<T>` | A component that is created or fetched later |
| `@OnStart`, `@OnClose` | Life cycle, closing happens in reverse order |

Missing components and cycles are found before the first object is created, with a clear message:
`Cycle: chicken -> egg -> chicken`.

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `ShopApp`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Run the tests with `mvn test`.

## What I Learned

- Inversion of control and why it makes classes easier to test
- Reflection: constructors, parameters and their generic types
- Finding cycles with a depth-first search
- Scanning the classpath
