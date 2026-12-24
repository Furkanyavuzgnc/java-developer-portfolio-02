# 137 – WebSocket Whiteboard

A drawing board that is shared between browsers. Everybody sees the lines of all others immediately.

## Features

- WebSocket protocol (RFC 6455) written from scratch
- One thread serves all clients with a non-blocking selector
- New users get the complete drawing
- Pages of other websites cannot connect to the server
- Dead connections are found with pings

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `WhiteboardApp`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Open <http://localhost:8080> in two browser windows and draw. Another port:
`mvn compile exec:java -Dexec.args="9000"`. Run the tests with `mvn test`.

## Structure

| Package | Task |
|---|---|
| `websocket` | Protocol and network, knows nothing about drawing |
| `whiteboard` | The application |
| `whiteboard.html` | The page with the canvas |

## Limits

The server only accepts connections from this computer and uses no encryption. The drawing is lost when the
server stops, and only the last 20,000 lines are kept.

## What I Learned

- The WebSocket handshake and the structure of frames
- NIO: selectors, non-blocking channels and incomplete reads and writes
- Limits for every client: size of messages, waiting data and time
- Why servers on localhost must check the origin of a request
