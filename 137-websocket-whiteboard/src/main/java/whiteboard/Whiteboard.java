// 137-Whiteboard.java
// Author: Furkan Yavuz Genç
// Description: The shared drawing. Checks everything that clients send and
// forwards it to the others.

package whiteboard;

import websocket.Connection;
import websocket.ProtocolException;
import websocket.WebSocketHandler;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Pattern;

/*
 * Messages:
 *   line #ff0000 4 0.1 0.2 0.3 0.4    color, width, start and end (0 to 1)
 *   clear
 *   users 3                           only from the server
 */
public final class Whiteboard implements WebSocketHandler {

    private static final Pattern LINE = Pattern.compile("line #[0-9a-f]{6} ([1-9]|[1-3][0-9]|40)( (0(\\.[0-9]{1,4})?|1)){4}");

    private final int maxLines;
    private final Set<Connection> users = new LinkedHashSet<>();

    // New users need the complete drawing. The oldest lines are forgotten.
    private final Deque<String> lines = new ArrayDeque<>();

    public Whiteboard(int maxLines) {
        this.maxLines = maxLines;
    }

    @Override
    public void opened(Connection connection) {
        lines.forEach(connection::send);
        users.add(connection);
        sendUserCount();
    }

    @Override
    public void received(Connection sender, String text) throws ProtocolException {

        if (text.equals("clear")) {
            lines.clear();
        } else if (LINE.matcher(text).matches()) {
            lines.addLast(text);
            if (lines.size() > maxLines) {
                lines.removeFirst();
            }
        } else {
            // Never forward unknown messages: other clients would trust them.
            throw new ProtocolException(ProtocolException.NOT_ALLOWED, "Unknown message.");
        }

        for (Connection user : users) {
            if (user != sender) {
                user.send(text);
            }
        }
    }

    @Override
    public void closed(Connection connection) {
        if (users.remove(connection)) {
            sendUserCount();
        }
    }

    private void sendUserCount() {
        users.forEach(user -> user.send("users " + users.size()));
    }
}
