// 071-DuplicateGroup.java
// Author: Furkan Yavuz Genç
// Description: A group of files with the same content, together with the
// space that the extra copies use.

package finder;

import java.nio.file.Path;
import java.util.List;

public record DuplicateGroup(long fileSize, List<Path> files) {

    // One copy is needed, all others only waste space.
    public long wastedBytes() {
        return fileSize * (files.size() - 1);
    }
}
