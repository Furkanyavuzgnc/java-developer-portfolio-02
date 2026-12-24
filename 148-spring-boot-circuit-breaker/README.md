# 148 – Circuit Breaker between Two Services

A trip service asks a weather service. If the weather service fails, the trip service still answers quickly. The
circuit breaker is written from scratch.

## Features

- Two Spring Boot services that talk over HTTP
- Circuit breaker with a sliding window and trial calls
- Timeouts and a fallback: the last known weather, or a general recommendation
- The weather service can fail on purpose for trying it out

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `DemoApp`.

Or from a terminal with Maven:

```
mvn spring-boot:run
```

The demo starts both services, makes the weather service slow and shows the reaction. To play with it yourself,
start `weather.WeatherApplication` and `trips.TripsApplication`. Run the tests with `mvn test`.

| Method | Address | |
|---|---|---|
| GET | `http://localhost:8080/trips/oslo` | A recommendation for Ankara, Izmir, Berlin or Oslo |
| GET | `http://localhost:8080/breaker` | The state of the circuit breaker |
| PUT | `http://localhost:8081/simulation/SLOW` | Also `ERROR` and `OK` |

## The Three States

| State | Meaning |
|---|---|
| `CLOSED` | Normal, all calls are allowed and observed |
| `OPEN` | Too many failures: no calls for 5 seconds, the fallback is used immediately |
| `HALF_OPEN` | Two trial calls decide whether to close or to open again |

In real projects, a library like Resilience4j is a good choice.

## What I Learned

- Why the failure of one service must not spread to others
- State machines that are used by many threads
- Timeouts and fallbacks
- Starting two Spring Boot applications in one test
