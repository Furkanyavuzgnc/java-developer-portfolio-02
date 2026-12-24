// 096-Action.java
// Author: Furkan Yavuz Genç
// Description: One step of the synchronization. A sealed interface lists all
// possible steps.

package sync;

import java.nio.file.Path;

public sealed interface Action {

    // The path relative to both folders.
    Path path();

    record CreateFolder(Path path) implements Action {
    }

    record CopyNew(Path path, long size) implements Action {
    }

    record Update(Path path, long size, boolean targetIsNewer) implements Action {
    }

    record DeleteFile(Path path) implements Action {
    }

    record DeleteFolder(Path path) implements Action {
    }
}
