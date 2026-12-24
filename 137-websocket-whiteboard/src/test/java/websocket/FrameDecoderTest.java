// 137-FrameDecoderTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the protocol with correct and wrong frames.

package websocket;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FrameDecoderTest {

    private final Random random = new Random(137);

    private byte[] frame(int firstByte, byte[] data) {
        ByteBuffer buffer = ByteBuffer.allocate(data.length + 14).put((byte) firstByte);
        if (data.length < 126) {
            buffer.put((byte) (0x80 | data.length));
        } else if (data.length < 65_536) {
            buffer.put((byte) 0xFE).putShort((short) data.length);
        } else {
            buffer.put((byte) 0xFF).putLong(data.length);
        }
        byte[] mask = new byte[4];
        random.nextBytes(mask);
        buffer.put(mask);
        for (int i = 0; i < data.length; i++) {
            buffer.put((byte) (data[i] ^ mask[i % 4]));
        }
        byte[] result = new byte[buffer.position()];
        buffer.flip().get(result);
        return result;
    }

    // Messages of all sizes, split into frames, mixed with pings, and the bytes
    // arrive in pieces of random size.
    @Test
    void readsMessagesFromAnyPieces() throws ProtocolException {

        for (int round = 0; round < 200; round++) {

            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            List<String> expected = new ArrayList<>();

            for (int i = 0; i < 20; i++) {
                int[] limits = {5, 130, 70_000};
                String text = "aü€😀".repeat(random.nextInt(limits[random.nextInt(3)]) / 4 + 1);
                expected.add(text);
                byte[] data = text.getBytes(StandardCharsets.UTF_8);
                int cut = random.nextInt(data.length + 1);
                if (random.nextBoolean()) {
                    stream.writeBytes(frame(0x81, data));
                } else {
                    // Also cuts letters into two parts
                    stream.writeBytes(frame(0x01, Arrays.copyOf(data, cut)));
                    stream.writeBytes(frame(0x89, new byte[0]));
                    stream.writeBytes(frame(0x80, Arrays.copyOfRange(data, cut, data.length)));
                }
            }

            FrameDecoder decoder = new FrameDecoder(1_000_000);
            List<String> actual = new ArrayList<>();
            byte[] all = stream.toByteArray();

            for (int from = 0; from < all.length; ) {
                int size = Math.min(all.length - from, 1 + random.nextInt(random.nextBoolean() ? 5 : 50_000));
                for (Message message : decoder.decode(ByteBuffer.wrap(all, from, size))) {
                    if (message instanceof Message.Text(var text)) {
                        actual.add(text);
                    }
                }
                from += size;
            }

            assertEquals(expected, actual);
        }
    }

    @ParameterizedTest
    @CsvSource({
            "8100, 1002",               // not masked
            "C180, 1002",               // reserved bit
            "8380, 1002",               // unknown opcode
            "8280, 1003",               // binary
            "0980, 1002",               // divided ping
            "89FE, 1002",               // ping with a long length
            "888100000000FF, 1002",     // close code with one byte
            "808000000000, 1002",       // nothing to continue
            "010000, 1002",             // not masked
            "01800000000081800000, 1002",
            "81FF7FFFFFFFFFFFFFFF00000000, 1009",
            "81FFFFFFFFFFFFFFFFFF00000000, 1009",
            "81FE040100000000, 1009",   // 1025 bytes, but 1024 are allowed
            "818200000000C328, 1007"})  // invalid UTF-8
    void refusesWrongFrames(String hex, int code) {
        FrameDecoder decoder = new FrameDecoder(1024);
        byte[] bytes = HexFormat.of().parseHex(hex);
        ProtocolException error = assertThrows(ProtocolException.class, () -> {
            decoder.decode(ByteBuffer.wrap(bytes));
            // Some mistakes are only visible when the next frame is complete.
            decoder.decode(ByteBuffer.wrap(frame(0x81, new byte[0])));
        });
        assertEquals(code, error.code());
    }

    @Test
    void manySmallPartsCannotBeatTheLimit() throws ProtocolException {
        FrameDecoder decoder = new FrameDecoder(100);
        decoder.decode(ByteBuffer.wrap(frame(0x01, new byte[60])));
        ProtocolException error = assertThrows(ProtocolException.class,
                () -> decoder.decode(ByteBuffer.wrap(frame(0x00, new byte[60]))));
        assertEquals(1009, error.code());
    }

    // The example of RFC 6455
    @Test
    void calculatesTheAcceptKey() {
        HttpRequest request = new HttpRequest("GET", "/", Map.of("sec-websocket-key", "dGhlIHNhbXBsZSBub25jZQ=="));
        assertEquals("s3pPLMBiTxaQ9kYGzzhZRbK+xOo=", request.acceptKey());
    }
}
