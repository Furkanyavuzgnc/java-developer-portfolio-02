// 135-ContainerException.java
// Author: Furkan Yavuz Genç
// Description: The components do not fit together or cannot be created.

package inject;

public class ContainerException extends RuntimeException {

    public ContainerException(String message) {
        super(message);
    }

    public ContainerException(String message, Throwable cause) {
        super(message, cause);
    }
}
