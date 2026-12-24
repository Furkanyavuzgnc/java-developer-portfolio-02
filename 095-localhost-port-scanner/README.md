# 095 – Localhost Port Scanner

Shows which ports of your own computer are open, for example to find out which program
already uses port 8080.

> The address is fixed to `localhost`. The program cannot scan other computers.

## Features

- Scans all 65,535 ports with virtual threads
- Shows the usual service of a port and the greeting of the server, if there is one
- Can open a test port, so there is always something to find

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `PortScannerApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out PortScannerApp
```

The service names are only guesses based on the port number.

## What I Learned

- Connecting to sockets with timeouts
- Starting one virtual thread for each blocking task
- Limiting the number of open connections with a semaphore
- Listening without sending any data
