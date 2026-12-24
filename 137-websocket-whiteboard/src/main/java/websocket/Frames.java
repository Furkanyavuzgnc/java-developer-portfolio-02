// 137-Frames.java
// Author: Furkan Yavuz Genç
// Description: Creates the frames that the server sends.

package websocket;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/*
 *   byte 0   1 bit: last frame of the message, 3 bits: reserved, 4 bits: opcode
 *   byte 1   1 bit: masked, 7 bits: length
 *            length 126: the real length follows in 2 bytes
 *            length 127: the real length follows in 8 bytes
 *   4 bytes  mask, only in frames from the client
 *   ...      the data
 */
public final class Frames {

    static final int CONTINUATION = 0;
    static final int TEXT = 1;
    static final int BINARY = 2;
    static final int CLOSE = 8;
    static final int PING = 9;
    static final int PONG = 10;

    private Frames() {
    }

    public static ByteBuffer text(String text) {
        return frame(TEXT, text.getBytes(StandardCharsets.UTF_8));
    }

    public static ByteBuffer ping() {
        return frame(PING, new byte[0]);
    }

    public static ByteBuffer pong(byte[] data) {
        return frame(PONG, data);
    }

    public static ByteBuffer close(int code) {
        return frame(CLOSE, new byte[]{(byte) (code >> 8), (byte) code});
    }

    private static ByteBuffer frame(int opcode, byte[] data) {

        ByteBuffer buffer = ByteBuffer.allocate(data.length + 10);
        buffer.put((byte) (0x80 | opcode));

        if (data.length < 126) {
            buffer.put((byte) data.length);
        } else if (data.length < 65_536) {
            buffer.put((byte) 126).putShort((short) data.length);
        } else {
            buffer.put((byte) 127).putLong(data.length);
        }

        return buffer.put(data).flip();
    }
}
