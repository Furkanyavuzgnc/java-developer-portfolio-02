// 071-DemoFolder.java
// Author: Furkan Yavuz Genç
// Description: Creates a temporary folder with some duplicates, so that the
// program can be tried without real files.

package finder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public final class DemoFolder {

    private DemoFolder() {
    }

    public static Path create() throws IOException {

        Path folder = Files.createTempDirectory("duplicate-demo");
        Path photos = Files.createDirectories(folder.resolve("photos/2024"));
        Path backup = Files.createDirectories(folder.resolve("backup"));

        byte[] picture = new byte[50_000];
        Arrays.fill(picture, (byte) 7);
        Files.write(photos.resolve("beach.jpg"), picture);
        Files.write(backup.resolve("beach-copy.jpg"), picture);
        Files.write(backup.resolve("IMG_0042.jpg"), picture);

        // The same size and beginning, but the last byte is different.
        picture[picture.length - 1] = 8;
        Files.write(photos.resolve("almost-the-same.jpg"), picture);

        Files.writeString(folder.resolve("notes.txt"), "Buy milk and bread.");
        Files.writeString(backup.resolve("notes-old.txt"), "Buy milk and bread.");
        Files.writeString(folder.resolve("todo.txt"), "Fix milk and bread.");
        Files.writeString(folder.resolve("empty.txt"), "");
        return folder;
    }
}
