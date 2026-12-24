// 147-ProtocolException.java
// Author: Furkan Yavuz Genç
// Description: The client does not speak the protocol correctly. The
// connection must be closed.

package resp;

public class ProtocolException extends Exception {

    public ProtocolException(String message) {
        super(message);
    }
}
