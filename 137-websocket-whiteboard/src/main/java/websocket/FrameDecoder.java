// 137-FrameDecoder.java
// Author: Furkan Yavuz Genç
// Description: Collects bytes until frames and messages are complete. The
// network can split the data at any place.

package websocket;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class FrameDecoder {

    private final int maxMessage;

    // Bytes of a frame that is not complete
    private byte[] buffer = new byte[512];
    private int count;

    // The parts of a message that was sent in several frames, or null
    private ByteArrayOutputStream fragments;

    public FrameDecoder(int maxMessage) {
        this.maxMessage = maxMessage;
    }

    // Adds new bytes and returns all messages that are now complete.
    public List<Message> decode(ByteBuffer input) throws ProtocolException {

        int added = input.remaining();
        if (count + added > buffer.length) {
            buffer = Arrays.copyOf(buffer, Math.max(buffer.length * 2, count + added));
        }
        input.get(buffer, count, added);
        count += added;

        List<Message> messages = new ArrayList<>();
        int position = 0;

        while (true) {

            int length = frameLength(position);

            if (length < 0) {
                break;
            }

            Message message = readFrame(position, length);
            if (message != null) {
                messages.add(message);
            }
            position += length;
        }

        // Keep only the beginning of the next frame.
        System.arraycopy(buffer, position, buffer, 0, count - position);
        count -= position;
        return messages;
    }

    private int headerLength(int start) {
        int size = buffer[start + 1] & 0x7F;
        return 2 + (size == 126 ? 2 : size == 127 ? 8 : 0) + 4;
    }

    // The size of the complete frame, or -1 if some bytes are still missing.
    // The header is checked as soon as possible, before memory is used.
    private int frameLength(int start) throws ProtocolException {

        if (count - start < 2) {
            return -1;
        }

        int first = buffer[start];
        int opcode = first & 0x0F;
        int size = buffer[start + 1] & 0x7F;

        if ((first & 0x70) != 0) {
            throw new ProtocolException(ProtocolException.PROTOCOL_ERROR, "Reserved bits are used.");
        }
        if (opcode > Frames.BINARY && opcode < Frames.CLOSE || opcode > Frames.PONG) {
            throw new ProtocolException(ProtocolException.PROTOCOL_ERROR, "Unknown opcode " + opcode + ".");
        }
        if ((buffer[start + 1] & 0x80) == 0) {
            throw new ProtocolException(ProtocolException.PROTOCOL_ERROR, "Clients must mask their data.");
        }
        if (opcode >= Frames.CLOSE && (size > 125 || first >= 0)) {
            throw new ProtocolException(ProtocolException.PROTOCOL_ERROR, "Control frames must be short.");
        }
        if (opcode == Frames.BINARY) {
            throw new ProtocolException(ProtocolException.UNSUPPORTED, "Only text is supported.");
        }

        int header = headerLength(start);

        if (count - start < header) {
            return -1;
        }

        long length = switch (size) {
            case 126 -> ByteBuffer.wrap(buffer, start + 2, 2).getShort() & 0xFFFF;
            case 127 -> ByteBuffer.wrap(buffer, start + 2, 8).getLong();
            default -> size;
        };

        // A negative number means more than 2^63 bytes.
        if (length < 0 || length + (fragments == null ? 0 : fragments.size()) > maxMessage) {
            throw new ProtocolException(ProtocolException.TOO_LARGE, "The message is too large.");
        }

        int total = header + (int) length;
        return count - start < total ? -1 : total;
    }

    // Returns null if the message is not complete yet.
    private Message readFrame(int start, int length) throws ProtocolException {

        int header = headerLength(start);
        byte[] data = Arrays.copyOfRange(buffer, start + header, start + length);

        // The mask protects old proxy servers from data that looks like HTTP.
        for (int i = 0; i < data.length; i++) {
            data[i] ^= buffer[start + header - 4 + i % 4];
        }

        boolean last = buffer[start] < 0;

        return switch (buffer[start] & 0x0F) {
            case Frames.PING -> new Message.Ping(data);
            case Frames.PONG -> new Message.Pong();
            case Frames.CLOSE -> closeMessage(data);
            case Frames.TEXT -> {
                if (fragments != null) {
                    throw new ProtocolException(ProtocolException.PROTOCOL_ERROR, "The last message is not complete.");
                }
                if (last) {
                    yield text(data);
                }
                fragments = new ByteArrayOutputStream();
                fragments.writeBytes(data);
                yield null;
            }
            default -> {
                if (fragments == null) {
                    throw new ProtocolException(ProtocolException.PROTOCOL_ERROR, "There is nothing to continue.");
                }
                fragments.writeBytes(data);
                if (!last) {
                    yield null;
                }
                byte[] complete = fragments.toByteArray();
                fragments = null;
                yield text(complete);
            }
        };
    }

    private static Message closeMessage(byte[] data) throws ProtocolException {
        if (data.length == 1) {
            throw new ProtocolException(ProtocolException.PROTOCOL_ERROR, "The code has two bytes.");
        }
        return new Message.Close(data.length == 0 ? 1005 : ByteBuffer.wrap(data).getShort() & 0xFFFF);
    }

    // The bytes are checked after joining, because a letter can be split.
    private static Message text(byte[] data) throws ProtocolException {
        try {
            return new Message.Text(StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(data)).toString());
        } catch (CharacterCodingException e) {
            throw new ProtocolException(ProtocolException.INVALID_TEXT, "The text is not valid UTF-8.");
        }
    }
}
