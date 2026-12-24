// 147-CommandReader.java
// Author: Furkan Yavuz Genç
// Description: Collects received bytes and cuts them into commands.

package resp;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/*
 * TCP does not know messages. One read can return half a command or twenty
 * commands. This class keeps the rest until more bytes arrive.
 *
 *   *2 \r\n $4 \r\n ECHO \r\n $2 \r\n hi \r\n
 */
public final class CommandReader {

    private static final int MAX_ARGUMENTS = 100_000;
    private static final int MAX_LENGTH = 16 * 1024 * 1024;
    private static final int MAX_LINE = 64 * 1024;

    // More bytes are necessary.
    private static final int INCOMPLETE = -1;

    private byte[] bytes = new byte[4096];
    private int start;
    private int end;

    // The position behind the last finished command, counted from the beginning
    private long consumed;

    // Only used while reading one command
    private int position;

    public void add(ByteBuffer data) {
        int length = data.remaining();
        if (end + length > bytes.length) {
            byte[] target = end - start + length > bytes.length
                    ? new byte[Math.max(2 * bytes.length, end - start + length)] : bytes;
            System.arraycopy(bytes, start, target, 0, end - start);
            bytes = target;
            end -= start;
            start = 0;
        }
        data.get(bytes, end, length);
        end += length;
    }

    public long consumed() {
        return consumed;
    }

    // Returns null if the command is not complete yet. An empty list is an
    // empty line, which can be ignored.
    public List<String> next() throws ProtocolException {

        position = start;

        if (start == end) {
            return null;
        }

        List<String> command = bytes[start] == '*' ? readArray() : readInline();

        if (command != null) {
            consumed += position - start;
            start = position;
        }

        return command;
    }

    private List<String> readArray() throws ProtocolException {

        int count = readNumber('*', MAX_ARGUMENTS);

        if (count == INCOMPLETE) {
            return null;
        }

        List<String> command = new ArrayList<>(Math.min(count, 16));

        for (int i = 0; i < count; i++) {
            int length = readNumber('$', MAX_LENGTH);
            if (length == INCOMPLETE || end - position < length + 2) {
                return null;
            }
            command.add(new String(bytes, position, length, StandardCharsets.ISO_8859_1));
            position += length;
            if (bytes[position] != '\r' || bytes[position + 1] != '\n') {
                throw new ProtocolException("expected the end of a value");
            }
            position += 2;
        }

        return command;
    }

    private int readNumber(char type, int maximum) throws ProtocolException {

        if (position < end && bytes[position] != type) {
            throw new ProtocolException("expected '" + type + "'");
        }

        String line = readLine();

        if (line == null) {
            return INCOMPLETE;
        }
        if (!line.substring(1).matches("\\d{1,9}") || Integer.parseInt(line.substring(1)) > maximum) {
            throw new ProtocolException("invalid length");
        }

        return Integer.parseInt(line.substring(1));
    }

    private String readLine() throws ProtocolException {
        for (int i = position; i < end; i++) {
            if (bytes[i] == '\n') {
                int length = (i > position && bytes[i - 1] == '\r' ? i - 1 : i) - position;
                String line = new String(bytes, position, length, StandardCharsets.ISO_8859_1);
                position = i + 1;
                return line;
            }
            if (i - position > MAX_LINE) {
                throw new ProtocolException("too long line");
            }
        }
        return null;
    }

    // People can type simple commands with telnet: "SET name ann"
    private List<String> readInline() throws ProtocolException {
        String line = readLine();
        if (line == null) {
            return null;
        }
        return line.isBlank() ? List.of() : Arrays.asList(line.strip().split("\\s+"));
    }
}
