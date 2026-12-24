# 124 – Ticket Booking with Transactions

Books seats for shows. Paying and reserving happen together or not at all, even when many
customers want the same seat at the same moment.

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `BookingApp`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

The database (H2) runs inside of the program, nothing has to be installed. The data is lost at the end.
Run the tests with `mvn test`.

## Features

- Book, cancel and list bookings of different customers
- Simulation: 1000 simultaneous bookings for 60 seats
- Automatic repetition after deadlocks and conflicts

## How Double Bookings Are Prevented

1. `SELECT ... FOR UPDATE` locks the seats until the end of the transaction
2. All transactions lock in the same order, so they do not wait for each other in a circle
3. The balance is checked and changed in a single statement
4. The primary key of `booked_seat` would refuse a second booking in any case

## What I Learned

- Commit, rollback and what belongs into one transaction
- Row locks and deadlocks
- Which database errors can be repeated safely
- Rules inside of the database as an additional protection
