# 078 – TCP Chat Room

A chat room for many users that is built directly on TCP sockets.

## Features

- Unique names, public messages and private messages
- Commands: `/users`, `/msg <name> <text>`, `/me <action>`, `/help`, `/quit`
- One virtual thread per client
- A slow client cannot block the others, because every client has its own message queue
- Limits for the message length and the number of clients

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `ChatRoomApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out ChatRoomApp
```

1. Run the program and choose **1** to start the server.
2. Run it again (in IntelliJ IDEA: *Edit Configurations → Allow multiple instances*) and choose **2**.
3. Repeat step 2 for more users.

> Messages are not encrypted. Use it only in your own network.

## Example

```
Welcome, Ada! Type /help to see all commands.
* Ada joined the chat
Linus: Hello Ada!
(private) Linus: This message is only for you
```

## What I Learned

- `ServerSocket` and `Socket`
- Handling many clients with virtual threads
- Thread-safe collections and atomic methods such as `putIfAbsent`
- Producer and consumer threads with a `BlockingQueue`
