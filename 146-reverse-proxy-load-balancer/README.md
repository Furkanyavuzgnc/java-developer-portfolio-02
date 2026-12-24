# 146 – Reverse Proxy and Load Balancer

A server that forwards every request to one of several other servers. If one of them fails, the clients do not
notice it.

## Features

- Three strategies: round-robin with weights, least connections and client hash
- Health checks: broken servers get no requests until they work again
- Failed requests are sent to another server, but only if this is safe
- Large files and live streams are passed on without storing them in memory
- Status page at `/_proxy/status`

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `LoadBalancerDemo`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out -sourcepath src src/demo/LoadBalancerDemo.java
java -cp out demo.LoadBalancerDemo
```

The demo starts three servers itself. To use the proxy for your own servers, change `proxy.properties` and start
`ReverseProxyApp`.

## Which Strategy?

| Strategy | Good for |
|---|---|
| `round-robin` | Similar servers and short requests |
| `least-connections` | Some requests or servers are much slower than others |
| `client-hash` | A client should always reach the same server |

In the demo, all clients have the same address, so `client-hash` sends everything to one server.

## When Is a Request Repeated?

If the server could not be reached, or for `GET`, `HEAD` and `OPTIONS`. If the connection breaks after a `POST`
has been sent, nobody knows whether the server has already executed it. Repeating it could create an order twice,
so the client gets the error 502.

## Limits

The proxy speaks HTTP/1.1 without TLS and without WebSockets, and it only listens on `localhost`. The servers see
their own address as `Host`; the original one is in `X-Forwarded-Host`. The Java HTTP client reads the answer only
after the complete request was sent, so a server cannot answer a large upload while it is still running.

## What I Learned

- Strategies for distributing work
- Active and passive health checks
- Which HTTP headers belong to a connection and which to the message
- Idempotent requests and safe repetitions
