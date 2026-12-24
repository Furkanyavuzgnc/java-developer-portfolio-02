// 093-TextTools.java
// Author: Furkan Yavuz Genç
// Description: Creates larger commands for the functions of the edit menu.

package editor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

public final class TextTools {

    private TextTools() {
    }

    // Replace a range, for example when the user types over a selection.
    public static EditCommand replaceRange(TextBuffer buffer, int start, int end, String text, String name) {

        if (start == end) {
            return new InsertCommand(start, text);
        }

        DeleteCommand delete = new DeleteCommand(start, buffer.substring(start, end));
        return text.isEmpty() ? delete
                : new CompositeCommand(name, List.of(delete, new InsertCommand(start, text)));
    }

    public static Optional<EditCommand> replaceAll(TextBuffer buffer, String search, String replacement) {

        if (search.isEmpty()) {
            return Optional.empty();
        }

        String text = buffer.toString();
        List<EditCommand> commands = new ArrayList<>();

        // Work from the end to the beginning, so earlier positions stay valid.
        int position = text.lastIndexOf(search);

        while (position >= 0) {
            commands.add(replaceRange(buffer, position, position + search.length(), replacement, "Replace"));
            position = position < search.length() ? -1 : text.lastIndexOf(search, position - search.length());
        }

        return commands.isEmpty() ? Optional.empty()
                : Optional.of(new CompositeCommand("Replace All", commands));
    }

    public static Optional<EditCommand> transform(TextBuffer buffer, int start, int end,
                                                  UnaryOperator<String> function, String name) {

        String before = buffer.substring(start, end);
        String after = function.apply(before);
        return before.equals(after) ? Optional.empty()
                : Optional.of(replaceRange(buffer, start, end, after, name));
    }
}
