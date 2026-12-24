// 063-BinaryFile.java
// Author: Furkan Yavuz Genç
// Description: Reads a file in small pieces, so that even very large files
// need little memory. Supports dumping, searching, text extraction and
// comparing.

package hexdump;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class BinaryFile {

    private static final int MIN_TEXT_LENGTH = 5;

    private final Path path;
    private final long size;

    public BinaryFile(Path path) throws IOException {

        if (!Files.isRegularFile(path)) {
            throw new IllegalArgumentException("This is not a file: " + path);
        }

        this.path = path;
        this.size = Files.size(path);
    }

    public Path path() {
        return path;
    }

    public long size() {
        return size;
    }

    public String type() throws IOException {

        try (InputStream input = Files.newInputStream(path)) {
            return FileSignature.detect(input.readNBytes(FileSignature.HEADER_SIZE))
                    .map(FileSignature::title)
                    .orElse(size == 0 ? "Empty file" : "Unknown (maybe a text file)");
        }
    }

    // Return some dump lines. RandomAccessFile can jump to any offset.
    public List<String> dump(long offset, int lines) throws IOException {

        List<String> result = new ArrayList<>();
        byte[] buffer = new byte[HexFormatter.BYTES_PER_LINE];

        try (RandomAccessFile file = new RandomAccessFile(path.toFile(), "r")) {

            for (int line = 0; line < lines && offset < size; line++) {

                int length = (int) Math.min(buffer.length, size - offset);
                file.seek(offset);
                file.readFully(buffer, 0, length);

                result.add(HexFormatter.formatLine(offset, buffer, length));
                offset += length;
            }
        }

        return result;
    }

    // Find the offsets of a byte pattern.
    public List<Long> find(byte[] pattern, int maxResults) throws IOException {

        List<Long> offsets = new ArrayList<>();

        // This ring buffer always contains the last bytes of the stream.
        byte[] window = new byte[pattern.length];

        try (InputStream input = new BufferedInputStream(Files.newInputStream(path))) {

            long position = 0;
            int value;

            while (offsets.size() < maxResults && (value = input.read()) != -1) {

                window[(int) (position % window.length)] = (byte) value;
                position++;

                if (position >= pattern.length && matches(window, position, pattern)) {
                    offsets.add(position - pattern.length);
                }
            }
        }

        return offsets;
    }

    private boolean matches(byte[] window, long position, byte[] pattern) {

        for (int i = 0; i < pattern.length; i++) {
            if (window[(int) ((position + i) % window.length)] != pattern[i]) {
                return false;
            }
        }

        return true;
    }

    // Collect readable text that is hidden between binary data.
    public List<String> strings(int maxResults) throws IOException {

        List<String> result = new ArrayList<>();
        StringBuilder text = new StringBuilder();

        try (InputStream input = new BufferedInputStream(Files.newInputStream(path))) {

            int value;

            do {
                value = input.read();

                if (value >= 0x20 && value < 0x7F) {
                    text.append((char) value);
                } else {
                    if (text.length() >= MIN_TEXT_LENGTH) {
                        result.add(text.toString());
                    }
                    text.setLength(0);
                }
            } while (value != -1 && result.size() < maxResults);
        }

        return result;
    }

    // Return the offset of the first difference, or -1 for identical files.
    public long compare(BinaryFile other) throws IOException {
        return Files.mismatch(path, other.path);
    }
}
