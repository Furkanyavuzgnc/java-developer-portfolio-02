// 113-HttpException.java
// Author: Furkan Yavuz Genç
// Description: Stops the handling of a request with a status code.

package http;

public class HttpException extends Exception {

    private final HttpStatus status;

    public HttpException(HttpStatus status) {
        super(status.code() + " " + status.text());
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
