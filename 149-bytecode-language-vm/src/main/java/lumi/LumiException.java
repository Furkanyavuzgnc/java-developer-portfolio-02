// 149-LumiException.java
// Author: Furkan Yavuz Genç
// Description: An error in a Lumi program, while compiling or running.

package lumi;

public final class LumiException extends RuntimeException {

    public LumiException(int line, String message) {
        super("Line " + line + ": " + message);
    }

    // With the functions that were active when it happened
    LumiException(String message, String trace) {
        super(message + trace);
    }
}
