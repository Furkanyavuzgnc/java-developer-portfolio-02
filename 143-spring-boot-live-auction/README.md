# 143 – Live Auction with Spring Boot

An auction website. If somebody makes a bid, all open browsers show it immediately.

## Features

- Several auctions with a countdown
- Live updates with server-sent events (SSE)
- Many simultaneous bids without lost data
- A bid in the last 15 seconds extends the auction
- Finished auctions are closed automatically

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `AuctionApplication`.

Or from a terminal with Maven:

```
mvn spring-boot:run
```

Then open `http://localhost:8080` in two browser windows and bid with different names. Run the tests with
`mvn test`.

## Two Bids at the Same Time

Ann and Bob both see the price 50 and bid 55 and 60. Without protection, both transactions read 50, both bids
are accepted, and the one that is written last wins, even if it is the lower one.

Here, every auction has a version number. The update only works if the number is still the same as when reading.
Otherwise, the bid is checked again with the new price. The database rows are not locked while waiting, which is
good if conflicts are rare.

## Addresses

| Method | Path | Body |
|---|---|---|
| GET | `/api/auctions` | |
| POST | `/api/auctions` | `title`, `startPrice`, `increment`, `seconds` |
| GET | `/api/auctions/{id}/bids` | |
| POST | `/api/auctions/{id}/bids` | `bidder`, `amount` |
| GET | `/api/auctions/live` | the stream of events |

## Limits

There is no login, so everybody can use every name. The data is stored in memory. With several servers, the
events would have to be exchanged between them.

## What I Learned

- Optimistic locking with `@Version` and repeating a transaction
- Publishing events only after a successful commit
- Server-sent events with one queue per client
- Testing time-dependent code with a replaceable clock
