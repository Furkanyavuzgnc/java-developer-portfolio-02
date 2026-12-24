// 093-History.java
// Author: Furkan Yavuz Genç
// Description: Two stacks of commands. A new change clears the redo stack.

package editor;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class History {

    private final TextBuffer buffer;
    private final Deque<EditCommand> undoStack = new ArrayDeque<>();
    private final Deque<EditCommand> redoStack = new ArrayDeque<>();

    // The command that was last saved to a file. Null means: the empty start.
    private EditCommand savedAt;
    private boolean mergeAllowed;

    public History(TextBuffer buffer) {
        this.buffer = buffer;
    }

    public void execute(EditCommand command) {

        command.execute(buffer);
        redoStack.clear();

        EditCommand merged = mergeAllowed && !undoStack.isEmpty() ? undoStack.peek().mergeWith(command) : null;

        if (merged != null) {
            undoStack.pop();
            undoStack.push(merged);
        } else {
            undoStack.push(command);
        }

        mergeAllowed = true;
    }

    // Returns the new position of the caret.
    public int undo() {

        EditCommand command = undoStack.pop();
        command.undo(buffer);
        redoStack.push(command);
        mergeAllowed = false;
        return command.caretAfterUndo();
    }

    public int redo() {

        EditCommand command = redoStack.pop();
        command.execute(buffer);
        undoStack.push(command);
        mergeAllowed = false;
        return command.caretAfterExecute();
    }

    // Called when the caret was moved. The next letter starts a new step.
    public void breakMerging() {
        mergeAllowed = false;
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    // The newest step is the first element.
    public List<String> undoNames() {
        return undoStack.stream().map(EditCommand::name).toList();
    }

    public String redoName() {
        return redoStack.isEmpty() ? "" : redoStack.peek().name();
    }

    public void markSaved() {
        savedAt = undoStack.peek();
        mergeAllowed = false;
    }

    // Commands are compared by identity: two equal texts could have been typed
    // at different times.
    public boolean isModified() {
        return undoStack.peek() != savedAt;
    }
}
