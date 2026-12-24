# 105 – SQL Query Builder

A small library for writing SQL statements with Java methods. Values always become parameters,
so SQL injection is not possible through them.

## Usage

```java
Query query = Sql.select("title", "price")
        .from("book")
        .where(or(contains("title", "java"), le("price", 20)))
        .orderBy("title")
        .page(1, 10)
        .build();

try (PreparedStatement statement = query.prepare(connection)) { ... }
```

## Features

- `SELECT` with joins, groups, `HAVING`, subqueries and pages; `INSERT`, `UPDATE` and `DELETE`
- Optional filters: `Condition.none()` simply disappears
- Names of tables and columns are checked, because databases do not accept parameters for them
- `UPDATE` and `DELETE` without a condition need an explicit `allRows()`

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `QueryBuilderDemo`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

The demo uses an in-memory SQLite database. Run the tests with `mvn test`.

## What I Learned

- Fluent interfaces and the builder pattern
- How SQL injection works and how parameters prevent it
- Combining conditions like a tree
- Making dangerous operations explicit
