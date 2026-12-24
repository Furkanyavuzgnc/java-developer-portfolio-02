// 096-Snapshot.java
// Author: Furkan Yavuz Genç
// Description: A list of all files and folders below a folder. The keys are
// relative paths, so two snapshots can be compared.

package sync;

import java.nio.file.Path;
import java.util.List;
import java.util.NavigableMap;
import java.util.NavigableSet;

public record Snapshot(Path root, NavigableMap<Path, FileInfo> files, NavigableSet<Path> folders,
                       List<String> skipped) {
}
