// 093-CompositeCommand.java
// Author: Furkan Yavuz Genç
// Description: Several commands that belong together. "Replace all" is
// undone in one step.

package editor;

import java.util.List;

public record CompositeCommand(String name, List<EditCommand> commands) implements EditCommand {

    public CompositeCommand {
        commands = List.copyOf(commands);

        if (commands.isEmpty()) {
            throw new IllegalArgumentException("A composite command cannot be empty.");
        }
    }

    @Override
    public void execute(TextBuffer buffer) {
        commands.forEach(command -> command.execute(buffer));
    }

    // Undo in the opposite order, otherwise the positions would be wrong.
    @Override
    public void undo(TextBuffer buffer) {
        commands.reversed().forEach(command -> command.undo(buffer));
    }

    @Override
    public int caretAfterExecute() {
        return commands.getLast().caretAfterExecute();
    }

    @Override
    public int caretAfterUndo() {
        return commands.getFirst().caretAfterUndo();
    }
}
