// 114-SideBySide.java
// Author: Furkan Yavuz Genç
// Description: Prints both files next to each other and marks the changed
// words.

package output;

import diff.Edit;
import diff.Edit.Kind;
import diff.MyersDiff;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class SideBySide {

    private static final int WIDTH = 46;

    // Words, spaces and single symbols
    private static final Pattern WORDS = Pattern.compile("[\\p{L}\\p{N}]+|\\s+|[^\\p{L}\\p{N}\\s]");

    private SideBySide() {
    }

    public static String create(TextFile oldFile, TextFile newFile, List<Edit> edits) {

        StringBuilder out = new StringBuilder();
        List<String> deleted = new ArrayList<>();
        List<String> inserted = new ArrayList<>();

        for (Edit edit : edits) {
            switch (edit.kind()) {
                case DELETE -> deleted.add(clean(oldFile.lines().get(edit.oldIndex())));
                case INSERT -> inserted.add(clean(newFile.lines().get(edit.newIndex())));
                case KEEP -> {
                    appendChanges(out, deleted, inserted);
                    String line = clean(oldFile.lines().get(edit.oldIndex()));
                    appendRow(out, line, ' ', line);
                }
            }
        }

        appendChanges(out, deleted, inserted);
        return out.toString();
    }

    private static String clean(String line) {
        return line.stripTrailing().replace("\t", "    ");
    }

    // Place deleted and inserted lines next to each other. Lines at the same
    // place are probably two versions of the same line.
    private static void appendChanges(StringBuilder out, List<String> deleted, List<String> inserted) {

        for (int i = 0; i < Math.max(deleted.size(), inserted.size()); i++) {
            if (i >= inserted.size()) {
                appendRow(out, deleted.get(i), '<', "");
            } else if (i >= deleted.size()) {
                appendRow(out, "", '>', inserted.get(i));
            } else {
                String[] marked = markWords(deleted.get(i), inserted.get(i));
                appendRow(out, marked[0], '|', marked[1]);
            }
        }

        deleted.clear();
        inserted.clear();
    }

    // The same algorithm works for words: "[-two-]" and "{+four+}".
    static String[] markWords(String oldLine, String newLine) {

        List<String> oldWords = split(oldLine);
        List<String> newWords = split(newLine);
        StringBuilder left = new StringBuilder();
        StringBuilder right = new StringBuilder();

        for (Edit edit : MyersDiff.compare(oldWords, newWords)) {
            if (edit.kind() != Kind.INSERT) {
                String word = oldWords.get(edit.oldIndex());
                left.append(edit.kind() == Kind.KEEP ? word : "[-" + word + "-]");
            }
            if (edit.kind() != Kind.DELETE) {
                String word = newWords.get(edit.newIndex());
                right.append(edit.kind() == Kind.KEEP ? word : "{+" + word + "+}");
            }
        }

        // Join marks that follow each other directly.
        return new String[]{left.toString().replace("-][-", ""), right.toString().replace("+}{+", "")};
    }

    private static List<String> split(String line) {
        return WORDS.matcher(line).results().map(result -> result.group()).toList();
    }

    // Long lines continue in the next row.
    private static void appendRow(StringBuilder out, String left, char sign, String right) {

        int rows = Math.max(1, Math.ceilDiv(Math.max(left.length(), right.length()), WIDTH));

        for (int i = 0; i < rows; i++) {
            String line = String.format("%-" + WIDTH + "s %s %s", part(left, i), sign, part(right, i));
            out.append(line.stripTrailing()).append('\n');
        }
    }

    private static String part(String text, int row) {
        int start = Math.min(text.length(), row * WIDTH);
        return text.substring(start, Math.min(text.length(), start + WIDTH));
    }
}
