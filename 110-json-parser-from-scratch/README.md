# 110 – JSON Parser from Scratch

A small JSON library without any dependencies: it reads, writes and searches JSON.

## Usage

```java
Json value = Json.parse("{\"books\": [{\"title\": \"Old Maps\"}]}");
System.out.println(value.at("books[0].title").toJson());

switch (value) {
    case JsonObject(var members) -> ...
    case JsonArray(var items) -> ...
    ...
}
```

## Features

- Supports the complete JSON standard and rejects everything else
- Error messages with line and column
- Numbers keep all their digits
- Protected against extreme nesting and gigantic exponents
- Compact and readable output

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `JsonToolApp`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Without arguments the program shows an example. Commands: `check`, `pretty`, `small` and `get`,
for example `mvn compile exec:java -Dexec.args="get data/example.json books[1].title"`.

Run the tests with `mvn test`.

## Decision

A name that is used twice in the same object is an error. The standard does not forbid it,
but different programs read such texts differently.

## What I Learned

- Writing a recursive descent parser by hand
- Sealed interfaces and pattern matching with records
- Unicode escapes and surrogate pairs
- Testing a parser with random and damaged input
