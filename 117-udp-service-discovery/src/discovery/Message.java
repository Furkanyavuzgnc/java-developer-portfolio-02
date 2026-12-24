// 117-Message.java
// Author: Furkan Yavuz Genç
// Description: The messages of the protocol. Every message fits into one
// packet.

package discovery;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

/*
 * QUERY   "Who is there?"  Sent once at the start.
 * ALIVE   "I am here."     Sent regularly and as an answer to QUERY.
 * BYE     "I am leaving."  Sent when a service stops normally.
 */
sealed interface Message {

    // The first word also contains the version of the protocol.
    String PREFIX = "DISCOVERY1";

    record Query() implements Message {
    }

    record Alive(ServiceInfo service) implements Message {
    }

    record Bye(UUID id) implements Message {
    }

    default byte[] encode() {
        String text = switch (this) {
            case Query() -> PREFIX + " QUERY";
            case Alive(var service) -> String.join(" ", PREFIX, "ALIVE", service.id().toString(),
                    service.name(), service.type(), String.valueOf(service.port()));
            case Bye(var id) -> PREFIX + " BYE " + id;
        };
        return text.getBytes(StandardCharsets.US_ASCII);
    }

    // Any program can send any packet to our port. Unknown packets are simply
    // ignored and never cause an exception.
    static Optional<Message> decode(byte[] data, int length) {

        String[] parts = new String(data, 0, length, StandardCharsets.US_ASCII).split(" ", -1);

        if (parts.length < 2 || !parts[0].equals(PREFIX)) {
            return Optional.empty();
        }

        try {
            return switch (parts[1] + parts.length) {
                case "QUERY2" -> Optional.of(new Query());
                case "ALIVE6" -> Optional.of(new Alive(new ServiceInfo(UUID.fromString(parts[2]),
                        parts[3], parts[4], Integer.parseInt(parts[5]))));
                case "BYE3" -> Optional.of(new Bye(UUID.fromString(parts[2])));
                default -> Optional.empty();
            };
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
