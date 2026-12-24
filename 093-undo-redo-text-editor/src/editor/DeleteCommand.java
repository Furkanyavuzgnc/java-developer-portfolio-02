// 093-DeleteCommand.java
// Author: Furkan Yavuz Genç
// Description: Deletes text. The deleted part is stored in the command for
// undo.

package editor;

public record DeleteCommand(int position, String removed) implements EditCommand {

    @Override
    public void execute(TextBuffer buffer) {
        buffer.delete(position, position + removed.length());
    }

    @Override
    public void undo(TextBuffer buffer) {
        buffer.insert(position, removed);
    }

    @Override
    public int caretAfterExecute() {
        return position;
    }

    @Override
    public int caretAfterUndo() {
        return position + removed.length();
    }

    @Override
    public String name() {
        return "Deleting";
    }

    @Override
    public EditCommand mergeWith(EditCommand next) {

        if (!(next instanceof DeleteCommand(int nextPosition, String letter)) || letter.length() != 1) {
            return null;
        }

        // The Backspace key moves to the left, the Delete key stays in place.
        if (nextPosition == position - 1) {
            return new DeleteCommand(nextPosition, letter + removed);
        }

        return nextPosition == position ? new DeleteCommand(position, removed + letter) : null;
    }
}
