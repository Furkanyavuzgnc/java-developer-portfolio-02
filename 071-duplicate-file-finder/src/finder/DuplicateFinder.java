// 071-DuplicateFinder.java
// Author: Furkan Yavuz Genç
// Description: Finds duplicates in three stages: same size, same beginning
// and same complete content. Each stage has fewer files to read.

package finder;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DuplicateFinder {

    // A function that may fail with an IOException.
    private interface KeyReader {
        String read(Path file) throws IOException;
    }

    private final long minimumSize;
    private final List<Path> unreadable = new ArrayList<>();
    private int scannedFiles;

    public DuplicateFinder(long minimumSize) {
        this.minimumSize = Math.max(1, minimumSize);
    }

    public ScanReport scan(Path folder) throws IOException {

        scannedFiles = 0;
        unreadable.clear();

        // Stage 1: files with different sizes can never be equal.
        Map<Long, List<Path>> bySize = collectBySize(folder);

        List<DuplicateGroup> groups = new ArrayList<>();
        int sameSize = 0;
        int fullyHashed = 0;

        for (Map.Entry<Long, List<Path>> entry : bySize.entrySet()) {

            if (entry.getValue().size() < 2) {
                continue;
            }

            sameSize += entry.getValue().size();

            // Stage 2: compare only the first bytes.
            for (List<Path> candidates : groupBy(entry.getValue(), FileHasher::quickHash)) {

                // Small files were already read completely in stage 2.
                if (entry.getKey() <= FileHasher.QUICK_BYTES) {
                    groups.add(new DuplicateGroup(entry.getKey(), candidates));
                    continue;
                }

                // Stage 3: compare the complete content.
                fullyHashed += candidates.size();

                for (List<Path> equal : groupBy(candidates, FileHasher::fullHash)) {
                    groups.add(new DuplicateGroup(entry.getKey(), equal));
                }
            }
        }

        groups.sort(Comparator.comparingLong(DuplicateGroup::wastedBytes).reversed());
        return new ScanReport(groups, scannedFiles, sameSize, fullyHashed, List.copyOf(unreadable));
    }

    private Map<Long, List<Path>> collectBySize(Path folder) throws IOException {

        Map<Long, List<Path>> bySize = new HashMap<>();

        Files.walkFileTree(folder, new SimpleFileVisitor<>() {

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {

                // Links are not regular files, so nothing is counted twice.
                if (attributes.isRegularFile()) {
                    scannedFiles++;

                    if (attributes.size() >= minimumSize) {
                        bySize.computeIfAbsent(attributes.size(), _ -> new ArrayList<>()).add(file);
                    }
                }

                return FileVisitResult.CONTINUE;
            }

            // A protected folder must not stop the whole scan.
            @Override
            public FileVisitResult visitFileFailed(Path file, IOException error) {
                unreadable.add(file);
                return FileVisitResult.CONTINUE;
            }
        });

        return bySize;
    }

    // Group files by a key and return only groups with at least two files.
    private Collection<List<Path>> groupBy(List<Path> files, KeyReader reader) {

        Map<String, List<Path>> groups = new HashMap<>();

        for (Path file : files) {
            try {
                groups.computeIfAbsent(reader.read(file), _ -> new ArrayList<>()).add(file);
            } catch (IOException e) {
                unreadable.add(file);
            }
        }

        groups.values().removeIf(group -> group.size() < 2);
        groups.values().forEach(group -> group.sort(Comparator.naturalOrder()));
        return groups.values();
    }
}
