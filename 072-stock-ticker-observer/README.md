# 072 – Stock Ticker with the Observer Pattern

A virtual stock exchange that informs different observers about price changes.
All companies and prices are invented.

## Features

- Observers for one symbol or for all symbols
- Four different observers: ticker display, price alert, portfolio and price history
- Subscriptions can be cancelled at any time, even during a notification
- A failing observer does not stop the others

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `StockTickerApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out StockTickerApp
```

## Example

```
> alert anka 125
The alert is active.

> next 10
  *** ALERT: ANKA rose to 125.31 (limit 125) ***
```

## What I Learned

- The Observer pattern: the exchange does not know its observers
- Cancelling subscriptions with a small functional interface
- Why a list must be copied before observers are called
- Calculating money with `BigDecimal`
