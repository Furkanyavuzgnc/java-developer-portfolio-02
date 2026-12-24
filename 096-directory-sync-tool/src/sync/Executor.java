// 096-Executor.java
// Author: Furkan Yavuz Genç
// Description: Carries out a plan. Only the target folder is changed.

package sync;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class Executor {

    // Returns the problems. One failed file does not stop the others.
    public List<String> execute(SyncPlan plan) {

        List<String> problems = new ArrayList<>();

        for (Action action : plan.actions()) {
            try {
                execute(action, plan.source().root().resolve(action.path()),
                        plan.target().root().resolve(action.path()));
            } catch (IOException e) {
                problems.add(action.path() + ": " + e);
            }
        }

        return problems;
    }

    private void execute(Action action, Path source, Path target) throws IOException {

        // The compiler checks that no action is forgotten.
        switch (action) {
            case Action.CreateFolder _ -> Files.createDirectories(target);
            case Action.CopyNew _, Action.Update _ -> copy(source, target);
            case Action.DeleteFile _, Action.DeleteFolder _ -> Files.deleteIfExists(target);
        }
    }

    // Copy to a temporary file first. If the program is stopped in the middle,
    // the old version of the file still exists.
    private void copy(Path source, Path target) throws IOException {

        Path temporary = Files.createTempFile(target.getParent(), ".sync-", ".tmp");

        try {
            Files.copy(source, temporary, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
