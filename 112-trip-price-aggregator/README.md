# 112 – Trip Price Aggregator

Asks seven travel companies for prices at the same time and finds the cheapest trip.
All companies and prices are simulated, no internet connection is used.

```
    312 ms  Sleep Inn       2 offers
    408 ms  Old Harbour     failed: The server of Old Harbour is not available.
   2001 ms  Turtle Travel   failed: No answer within 2000 ms.
```

## Features

- The answers are shown as soon as they arrive
- A time limit for slow providers and a second attempt for failed calls
- Problems of one provider do not affect the others
- Compares the time with asking one provider after another

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `TripPriceApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out TripPriceApp
```

## Important Methods of CompletableFuture

| Method | Used for |
|---|---|
| `supplyAsync` | Starting work in another thread |
| `orTimeout` | Limiting the time |
| `exceptionallyCompose` | Trying again after an error |
| `handle` | Turning success and failure into a normal result |
| `allOf` | Waiting for everything |

## What I Learned

- Combining asynchronous operations without blocking threads
- Why all requests must be started before waiting for the first one
- Handling partial failures
- Virtual threads as executor
