// 114-Hunk.java
// Author: Furkan Yavuz Genç
// Description: A group of changes together with some unchanged lines around
// them.

package diff;

import diff.Edit.Kind;

import java.util.ArrayList;
import java.util.List;

public record Hunk(List<Edit> edits) {

    // Changes that are close to each other belong to the same hunk.
    public static List<Hunk> group(List<Edit> edits, int context) {

        List<Hunk> hunks = new ArrayList<>();
        int start = -1;
        int lastChange = -1;

        for (int i = 0; i < edits.size(); i++) {

            if (edits.get(i).kind() == Kind.KEEP) {
                continue;
            }
            if (start >= 0 && i - lastChange > 2 * context + 1) {
                hunks.add(new Hunk(edits.subList(start, lastChange + context + 1)));
                start = -1;
            }
            if (start < 0) {
                start = Math.max(0, i - context);
            }

            lastChange = i;
        }

        if (start >= 0) {
            hunks.add(new Hunk(edits.subList(start, Math.min(edits.size(), lastChange + context + 1))));
        }

        return hunks;
    }

    // The heading of the unified format, for example "@@ -3,7 +3,8 @@".
    public String header() {
        int oldCount = (int) edits.stream().filter(edit -> edit.kind() != Kind.INSERT).count();
        int newCount = (int) edits.stream().filter(edit -> edit.kind() != Kind.DELETE).count();
        return "@@ -" + range(edits.getFirst().oldIndex(), oldCount)
                + " +" + range(edits.getFirst().newIndex(), newCount) + " @@";
    }

    // Lines are counted from 1. For an empty range, the line before is used.
    private static String range(int index, int count) {
        return (count == 0 ? index : index + 1) + (count == 1 ? "" : "," + count);
    }
}
