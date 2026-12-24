// 137-WebSocketHandler.java
// Author: Furkan Yavuz Genç
// Description: The application behind the server.

package websocket;

public interface WebSocketHandler {

    void opened(Connection connection);

    // An exception closes the connection with the code of the exception.
    void received(Connection connection, String text) throws ProtocolException;

    void closed(Connection connection);
}
