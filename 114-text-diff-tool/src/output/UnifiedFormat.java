// 114-UnifiedFormat.java
// Author: Furkan Yavuz Genç
// Description: Prints the format that is also used by git and patch.

package output;

import diff.Edit;
import diff.Hunk;

import java.util.List;

public final class UnifiedFormat {

    private UnifiedFormat() {
    }

    public static String create(TextFile oldFile, TextFile newFile, List<Edit> edits, int context) {

        StringBuilder out = new StringBuilder();
        out.append("--- ").append(oldFile.name()).append('\n');
        out.append("+++ ").append(newFile.name()).append('\n');

        for (Hunk hunk : Hunk.group(edits, context)) {
            out.append(hunk.header()).append('\n');
            for (Edit edit : hunk.edits()) {
                switch (edit.kind()) {
                    case KEEP -> append(out, ' ', oldFile, edit.oldIndex());
                    case DELETE -> append(out, '-', oldFile, edit.oldIndex());
                    case INSERT -> append(out, '+', newFile, edit.newIndex());
                }
            }
        }

        return out.toString();
    }

    private static void append(StringBuilder out, char sign, TextFile file, int index) {
        // The line still contains its own line break.
        String line = file.lines().get(index);
        out.append(sign).append(line);
        if (!line.endsWith("\n")) {
            out.append("\n\\ No newline at end of file\n");
        }
    }
}
