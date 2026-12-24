# 074 – Expense Tracker with SQLite

A console application that stores expenses in a local SQLite database and creates reports.

## Features

- Add, search and delete expenses
- Monthly budgets with a warning when they are exceeded
- Monthly report by category and a yearly bar chart
- The data stays in `expenses.db`; no database server is needed

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `ExpenseTrackerApp`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Java may print a warning about native access. It comes from the SQLite driver and can be ignored,
or hidden with the VM option `--enable-native-access=ALL-UNNAMED`.

## Database

```
category (id, name, budget_cents)
    1 |
      | n
expense  (id, category_id, spent_on, note, cents)
```

## Example

```
Category      Count        Total       Budget
Food              3       184.90       150.00  OVER BUDGET!
Transport         2        40.00            -
Total for 2026-03: 224.90
```

## What I Learned

- Connecting to SQLite with JDBC and try-with-resources
- `PreparedStatement` as protection against SQL injection
- `JOIN`, `GROUP BY`, `HAVING` and upserts
- Transactions with commit and rollback
- Storing money as whole cents
