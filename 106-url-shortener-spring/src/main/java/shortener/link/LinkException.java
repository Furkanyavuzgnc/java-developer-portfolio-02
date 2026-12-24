// 106-LinkException.java
// Author: Furkan Yavuz Genç
// Description: An error with a matching HTTP status.

package shortener.link;

import org.springframework.http.HttpStatus;

public class LinkException extends RuntimeException {

    private final HttpStatus status;

    public LinkException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
