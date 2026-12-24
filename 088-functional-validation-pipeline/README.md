# 088 – Functional Validation Pipeline

A small validation library. Rules are functions that can be combined, and all errors are collected
instead of stopping at the first one.

## Usage

```java
Rule<Address> address = all(
        field("city", Address::city, notBlank().andThen(length(2, 50))),
        field("postalCode", Address::postalCode, matches("\\d{5}", "must have 5 digits")));

switch (address.validate(value)) {
    case Valid<Address>(Address a) -> save(a);
    case Invalid<Address>(List<ValidationError> errors) -> show(errors);
}
```

## Features

- `and` collects all errors, `andThen` stops at the first one, `when` adds a condition
- Rules for nested objects and lists with exact paths such as `items[1].price`
- A `Result` type with `map`, `flatMap` and `combine`

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `ValidationPipelineApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out ValidationPipelineApp
```

## Example

```
INVALID, 10 problem(s):
 - customer: is required
 - email: is not a valid email address
 - items[1].price: must be between 0.01 and 10000.0
```

## What I Learned

- Writing functions that return functions
- Errors as values instead of exceptions
- Sealed interfaces with record patterns
- The difference between `flatMap` (depends on the first result) and `combine` (independent)
