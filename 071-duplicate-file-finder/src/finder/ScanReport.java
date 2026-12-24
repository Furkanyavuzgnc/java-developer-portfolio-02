// 071-ScanReport.java
// Author: Furkan Yavuz Genç
// Description: The result of a scan with statistics about the work of every
// stage.

package finder;

import java.nio.file.Path;
import java.util.List;

public record ScanReport(List<DuplicateGroup> groups, int scannedFiles, int sameSizeFiles,
                         int fullyHashedFiles, List<Path> unreadable) {

    public long wastedBytes() {
        return groups.stream().mapToLong(DuplicateGroup::wastedBytes).sum();
    }
}
