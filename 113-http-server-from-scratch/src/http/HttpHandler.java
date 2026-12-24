// 113-HttpHandler.java
// Author: Furkan Yavuz Genç
// Description: Answers requests. The server does not know what the handler
// does.

package http;

import java.io.IOException;

@FunctionalInterface
public interface HttpHandler {

    HttpResponse handle(HttpRequest request) throws IOException, HttpException;
}
