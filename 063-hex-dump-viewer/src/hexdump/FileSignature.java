// 063-FileSignature.java
// Author: Furkan Yavuz Genç
// Description: Known "magic numbers" at the beginning of files. They reveal
// the real type even if the file extension is wrong.

package hexdump;

import java.util.Arrays;
import java.util.Optional;

public enum FileSignature {

    PNG("PNG image", 0, "89 50 4E 47 0D 0A 1A 0A"),
    JPEG("JPEG image", 0, "FF D8 FF"),
    GIF("GIF image", 0, "47 49 46 38"),
    BMP("BMP image", 0, "42 4D"),
    PDF("PDF document", 0, "25 50 44 46 2D"),
    ZIP("ZIP archive (also JAR, DOCX, XLSX)", 0, "50 4B 03 04"),
    GZIP("GZIP archive", 0, "1F 8B"),
    SEVEN_ZIP("7-Zip archive", 0, "37 7A BC AF 27 1C"),
    JAVA_CLASS("Java class file", 0, "CA FE BA BE"),
    WINDOWS_EXE("Windows program", 0, "4D 5A"),
    ELF("Linux program", 0, "7F 45 4C 46"),
    SQLITE("SQLite database", 0, "53 51 4C 69 74 65 20 66 6F 72 6D 61 74 20 33 00"),
    WAV("WAV audio", 8, "57 41 56 45"),
    MP3("MP3 audio", 0, "49 44 33"),
    UTF8_BOM("Text with UTF-8 byte order mark", 0, "EF BB BF");

    // The longest signature needs this many bytes from the start of a file.
    public static final int HEADER_SIZE = 16;

    private final String title;
    private final int offset;
    private final byte[] bytes;

    FileSignature(String title, int offset, String hex) {
        this.title = title;
        this.offset = offset;
        this.bytes = HexFormatter.parseHex(hex);
    }

    public String title() {
        return title;
    }

    public static Optional<FileSignature> detect(byte[] header) {
        return Arrays.stream(values()).filter(signature -> signature.matches(header)).findFirst();
    }

    private boolean matches(byte[] header) {

        int end = offset + bytes.length;
        return header.length >= end && Arrays.equals(header, offset, end, bytes, 0, bytes.length);
    }
}
