// 096-SnapshotReader.java
// Author: Furkan Yavuz Genç
// Description: Walks through a folder with a FileVisitor. Links are skipped,
// because they could lead out of the folder or in circles.

package sync;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.TreeSet;

public class SnapshotReader {

    public Snapshot read(Path root) throws IOException {

        TreeMap<Path, FileInfo> files = new TreeMap<>();
        TreeSet<Path> folders = new TreeSet<>();
        List<String> skipped = new ArrayList<>();

        Files.walkFileTree(root, new SimpleFileVisitor<>() {

            @Override
            public FileVisitResult preVisitDirectory(Path folder, BasicFileAttributes attributes) {
                if (!folder.equals(root)) {
                    folders.add(root.relativize(folder));
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {

                Path relative = root.relativize(file);

                if (attributes.isRegularFile()) {
                    files.put(relative, new FileInfo(attributes.size(), attributes.lastModifiedTime()));
                } else {
                    skipped.add(relative + " (link or special file)");
                }

                return FileVisitResult.CONTINUE;
            }

            // One unreadable file should not stop the whole program.
            @Override
            public FileVisitResult visitFileFailed(Path file, IOException error) {
                skipped.add(root.relativize(file) + " (not readable)");
                return FileVisitResult.CONTINUE;
            }
        });

        return new Snapshot(root, files, folders, skipped);
    }
}
