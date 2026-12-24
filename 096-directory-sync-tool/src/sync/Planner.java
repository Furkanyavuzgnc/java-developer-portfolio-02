// 096-Planner.java
// Author: Furkan Yavuz Genç
// Description: Compares two snapshots and creates the plan.

package sync;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Planner {

    // Some file systems save times only with a precision of two seconds.
    private static final long TIME_TOLERANCE_MILLIS = 2000;

    private final boolean compareContent;
    private final boolean deleteExtra;

    public Planner(boolean compareContent, boolean deleteExtra) {
        this.compareContent = compareContent;
        this.deleteExtra = deleteExtra;
    }

    public SyncPlan plan(Path source, Path target) throws IOException {

        Path from = source.toRealPath();
        Path to = target.toRealPath();

        // Otherwise the copied files would be found and copied again.
        if (from.startsWith(to) || to.startsWith(from)) {
            throw new IllegalArgumentException("One folder must not contain the other one.");
        }

        SnapshotReader reader = new SnapshotReader();
        return compare(reader.read(from), reader.read(to));
    }

    private SyncPlan compare(Snapshot source, Snapshot target) throws IOException {

        List<Action> actions = new ArrayList<>();

        if (deleteExtra) {
            // A skipped file is unknown and not missing, so deleting would be
            // dangerous after a read error.
            if (!source.skipped().isEmpty()) {
                throw new IllegalArgumentException("Deleting is not allowed, because some source files "
                        + "could not be read: " + source.skipped());
            }

            target.files().keySet().stream()
                    .filter(path -> !source.files().containsKey(path))
                    .forEach(path -> actions.add(new Action.DeleteFile(path)));

            // Deep folders first, because only empty folders can be deleted.
            target.folders().descendingSet().stream()
                    .filter(path -> !source.folders().contains(path))
                    .forEach(path -> actions.add(new Action.DeleteFolder(path)));
        }

        // A sorted set contains every parent before its children.
        source.folders().stream()
                .filter(path -> !target.folders().contains(path))
                .forEach(path -> actions.add(new Action.CreateFolder(path)));

        for (Map.Entry<Path, FileInfo> entry : source.files().entrySet()) {

            Path path = entry.getKey();
            FileInfo info = entry.getValue();
            FileInfo other = target.files().get(path);

            if (other == null) {
                actions.add(new Action.CopyNew(path, info.size()));
            } else if (isDifferent(source, target, path)) {
                boolean newer = other.modified().toMillis() > info.modified().toMillis() + TIME_TOLERANCE_MILLIS;
                actions.add(new Action.Update(path, info.size(), newer));
            }
        }

        return new SyncPlan(source, target, List.copyOf(actions));
    }

    // Size and time are fast to compare. Reading the content is slow but exact.
    private boolean isDifferent(Snapshot source, Snapshot target, Path path) throws IOException {

        FileInfo first = source.files().get(path);
        FileInfo second = target.files().get(path);

        if (first.size() != second.size()) {
            return true;
        }

        return compareContent
                ? Files.mismatch(source.root().resolve(path), target.root().resolve(path)) != -1
                : Math.abs(first.modified().toMillis() - second.modified().toMillis()) > TIME_TOLERANCE_MILLIS;
    }
}
