// 096-DemoFolders.java
// Author: Furkan Yavuz Genç
// Description: Creates two small example folders in the temporary directory
// of the system.

package sync;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;

public final class DemoFolders {

    private DemoFolders() {
    }

    public static Path create() throws IOException {

        Path demo = Files.createTempDirectory("sync-demo");
        Instant now = Instant.now();

        write(demo, "source/notes.txt", "New version of the notes", now);
        write(demo, "source/photos/2025/sea.txt", "A photo of the sea", now);
        write(demo, "source/photos/cat.txt", "A photo of a cat", now.minusSeconds(9000));
        write(demo, "source/report.txt", "Report", now.minusSeconds(9000));

        write(demo, "target/notes.txt", "Old notes", now.minusSeconds(5000));
        write(demo, "target/photos/cat.txt", "A photo of a cat", now.minusSeconds(9000));
        write(demo, "target/report.txt", "Report with changes", now.minusSeconds(100));
        write(demo, "target/old/draft.txt", "Not needed anymore", now.minusSeconds(9000));
        return demo;
    }

    private static void write(Path demo, String path, String text, Instant time) throws IOException {
        Path file = demo.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
        Files.setLastModifiedTime(file, FileTime.from(time));
    }
}
