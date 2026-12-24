// 137-Message.java
// Author: Furkan Yavuz Genç
// Description: Everything that a client can send.

package websocket;

public sealed interface Message {

    record Text(String text) implements Message {
    }

    record Ping(byte[] data) implements Message {
    }

    record Pong() implements Message {
    }

    // code = 1005 if the client gave no reason
    record Close(int code) implements Message {
    }
}
