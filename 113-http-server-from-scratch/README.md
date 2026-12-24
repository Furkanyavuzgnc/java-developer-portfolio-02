# 113 – HTTP Server from Scratch

A small web server that only uses sockets. It parses HTTP by itself and sends the files of a folder.

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `HttpServerApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out HttpServerApp
```

Then open `http://localhost:8080`. Another folder and port: `java -cp out HttpServerApp <folder> <port>`.
The server only accepts connections from the same computer.

## Features

- Several requests over the same connection (keep-alive)
- `GET` and `HEAD`, lists of folders and correct content types
- Caching with `ETag` and partial downloads with `Range`, so videos can be moved forward
- One virtual thread for each connection
- Limits for the size of requests, the number of connections and the waiting time

## Security

- Paths such as `/../secret.txt` and links to the outside are rejected
- File names are escaped before they become part of a page
- Ambiguous requests, for example with two lengths, are rejected

It is still a learning project and not made for the public internet. HTTPS, uploads and
chunked requests are not supported.

## What I Learned

- What a browser really sends and receives
- Reading a protocol byte by byte
- Status codes and important headers
- Typical attacks against web servers
