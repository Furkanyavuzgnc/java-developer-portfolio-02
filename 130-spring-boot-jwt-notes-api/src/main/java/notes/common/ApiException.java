// 130-ApiException.java
// Author: Furkan Yavuz Genç
// Description: An error that is shown to the client.

package notes.common;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
