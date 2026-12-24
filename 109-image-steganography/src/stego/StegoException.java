// 109-StegoException.java
// Author: Furkan Yavuz Genç
// Description: A problem that the user should see, for example a message
// that is too long.

package stego;

public class StegoException extends Exception {

    public StegoException(String message) {
        super(message);
    }
}
