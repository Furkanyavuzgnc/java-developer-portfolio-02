# 128 – Mini Test Framework

A small version of JUnit that shows how annotations, reflection and test runners work.

## Usage

```java
class ShoppingCartTest {

    @BeforeEach
    void createCart() { ... }

    @Test("large orders get a discount")
    @Cases({"7499, 9999", "7500, 9000"})
    void discount(int price, int expectedTotal) {
        cart.add("Desk", price);
        Check.equal(expectedTotal, cart.total());
    }
}
```

## Features

- `@Test` with name, expected exception and timeout; `@BeforeEach`, `@AfterEach`, `@Disabled`, `@Cases`
- Finds all test classes automatically
- Distinguishes failed checks from unexpected errors
- Short report with the line of the problem, exit code 1 after failures
- The framework is tested with itself

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `TestRunnerApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out TestRunnerApp
```

Run only some tests with a part of their name: `java -cp out TestRunnerApp discount`.
Some tests fail on purpose to show the report: `java -cp out TestRunnerApp FailingExamples`.

## Limits

Tests run one after another. A subclass should not override a `@BeforeEach` or `@AfterEach` method,
because it would be called twice.

## What I Learned

- Reading annotations at runtime
- Calling constructors and methods with reflection
- Why every test needs its own object
- Limiting the time of foreign code
