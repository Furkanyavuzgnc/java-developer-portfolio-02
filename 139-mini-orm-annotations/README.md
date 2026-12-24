# 139 – Mini ORM with Annotations

Stores Java objects in an SQLite database. No SQL is necessary, the annotations describe the tables.

```java
@Entity
public class Book {
    @Id
    private Long id;

    @Column(required = true)
    private Author author;
    ...
}

try (Session session = Session.open("jdbc:sqlite:library.db")) {
    Book book = session.query(Book.class).where("title", Operator.CONTAINS, "alice").first().orElseThrow();
    book.borrow();
    session.commit();
}
```

## Features

- Creates tables, inserts, updates, deletes and searches
- Numbers, texts, dates, enums, `BigDecimal` and references to other entities
- **Identity map**: every row is only one object
- **Dirty checking**: changes are found automatically, only changed columns are written
- **Unit of work**: everything is stored together or not at all
- References of many objects are loaded with one query (no N+1 problem)

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `LibraryApp`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

The program prints every SQL statement. Run the tests with `mvn test`.

## Limits

Collections are not supported: search with `where("author", author)` instead. Existing tables are not changed
when a class gets new fields. `BigDecimal` is stored as text without losing digits, but can therefore only be
searched for equal values.

## What I Learned

- Reading and writing private fields with reflection
- How Hibernate finds changes and why it needs a session
- The order of inserts and deletes when tables refer to each other
- Safe SQL: names come from the class, values are always parameters
