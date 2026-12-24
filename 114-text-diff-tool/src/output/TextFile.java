// 114-TextFile.java
// Author: Furkan Yavuz Genç
// Description: A text file whose lines keep their line breaks. A different
// line break is therefore also a difference.

package output;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public record TextFile(String name, List<String> lines) {

    public static TextFile read(Path file) throws IOException {
        return of(file.toString().replace('\\', '/'), Files.readString(file));
    }

    public static TextFile of(String name, String text) {
        // Split behind every line break, but keep it.
        return new TextFile(name, text.isEmpty() ? List.of() : List.of(text.split("(?<=\n)")));
    }
}
