# 138 – Property-Based Testing Library

Normal tests check examples. Here you describe a rule, and the library searches for a value that breaks it.
Afterwards it finds the **simplest** value with the same problem.

```java
Property.forAll(Generators.lists(Generators.integers(), 0, 50),
        list -> BuggyCode.sort(list).size() == list.size()).verify();
```

```
The property is wrong for: [0, 0]
  found as: [583039444, -2147483648, -2147483648]
```

`[0, 0]` immediately shows the mistake: equal numbers are lost.

## Features

- Generators for numbers, texts, lists, choices and pairs
- `map`, `filter`, `flatMap` and `combine` build new generators
- Simplifying works automatically, also for own generators
- Extreme values such as `Integer.MIN_VALUE` appear often
- Every failure can be repeated with its seed

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `ExamplesApp`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

The program finds four mistakes in small example methods. One of them only appears after a certain sequence of
calls: random commands are compared with the queue of the JDK. Run the tests with `mvn test`.

## How Shrinking Works

A generator does not create a value but a tree: the value and all simpler versions of it. `map` converts the
whole tree. After a failure, the library follows the branches that still fail until none is left.

## What I Learned

- Finding general rules for code instead of single examples
- Lazy trees with `Supplier` and `Stream`
- Combining small functions to powerful ones
- Model-based testing with random commands
