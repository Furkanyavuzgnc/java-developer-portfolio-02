# 065 – TDD String Toolkit

A small string library that was developed test first with JUnit.

## Features

- `slugify`, `toCamelCase`, `toSnakeCase`, `capitalize`
- `truncate` and `wrap` without breaking words
- `isPalindrome`, `hasBalancedBrackets`, `mask`
- Nested, parameterized and exception tests

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `ToolkitDemo`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Run the tests with the green arrow next to `StringToolkitTest` or with `mvn test`.

## Example

```
Text        : Learning Java step by step: write the test first!
slugify     : learning-java-step-by-step-write-the-test-first
truncate 20 : Learning Java...
```

## What I Learned

- The TDD cycle: write a failing test, make it pass, then clean up
- Grouping tests with `@Nested` and testing many inputs with `@CsvSource`
- Testing edge cases such as empty text and values exactly at the limit
- Handling accents and Turkish letters correctly
