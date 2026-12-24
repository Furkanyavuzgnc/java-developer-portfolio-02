# 094 – Subscription Billing with Mockito

Renews subscriptions, repeats failed payments and cancels unpaid subscriptions.
The main topic is testing this logic without a real payment provider.

## Features

- Retries after 1, 3 and 5 days, then the subscription is cancelled
- Technical errors are separated from declined cards
- Idempotency keys prevent paying twice
- Correct billing days, also for the last day of a month

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `BillingDemo`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Run the tests with `mvn test`.

## What the Tests Show

| Mockito feature | Used for |
|---|---|
| `when(...).thenReturn / thenThrow` | successful payments, declined cards and timeouts |
| `verify` with `never` and `times` | nobody is charged twice |
| `ArgumentCaptor` | checking the saved subscription |
| `InOrder` | saving happens before the email |

## What I Learned

- Designing classes with interfaces and constructor injection
- Replacing the clock in tests
- When mocks help and when simple values are enough
