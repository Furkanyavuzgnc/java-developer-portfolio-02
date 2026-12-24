// 080-IniException.java
// Author: Furkan Yavuz Genç
// Description: Reports a problem in a configuration file together with the
// line number.

package ini;

public class IniException extends RuntimeException {

    public IniException(String message) {
        super(message);
    }

    public IniException(int line, String message) {
        super("Line " + line + ": " + message);
    }
}
