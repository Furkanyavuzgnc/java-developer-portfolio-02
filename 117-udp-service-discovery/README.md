# 117 – UDP Service Discovery

Programs on the same computer find each other without a central server and without any configuration.

```
> announce photos web 8080
[+] photos (web) on port 8080
[+] printer1 (printer) on port 9100
[-] printer1 (printer) on port 9100: no sign of life
```

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `ServiceDiscoveryApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out ServiceDiscoveryApp
```

Start the program in two or more terminals (in IntelliJ IDEA: *Edit Configurations > Allow multiple instances*).

## How It Works

| Message | Meaning |
|---|---|
| `QUERY` | "Who is there?", sent once at the start |
| `ALIVE` | "I am here", sent every second |
| `BYE` | "I am leaving", sent at the normal end |

A service that is silent for 3.5 seconds is removed. The command `crash` ends the program without `BYE`
to show this.

## Notes

- Only the loopback interface is used, so nothing is sent to other computers
- The announced services are only examples, no real server is started on the port
- The messages are not signed: every program on the computer could send wrong announcements

## What I Learned

- UDP, multicast groups and the option to share a port
- Recognizing failures with heartbeats and timeouts
- Designing a protocol for unreliable packets
- Ignoring invalid messages from the network safely
