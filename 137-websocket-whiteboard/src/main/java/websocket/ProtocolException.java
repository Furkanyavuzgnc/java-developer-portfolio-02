// 137-ProtocolException.java
// Author: Furkan Yavuz Genç
// Description: The client broke the rules of the protocol. The code is sent
// back before closing.

package websocket;

public class ProtocolException extends Exception {

    public static final int PROTOCOL_ERROR = 1002;
    public static final int UNSUPPORTED = 1003;
    public static final int INVALID_TEXT = 1007;
    public static final int NOT_ALLOWED = 1008;
    public static final int TOO_LARGE = 1009;

    private final int code;

    public ProtocolException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int code() {
        return code;
    }
}
