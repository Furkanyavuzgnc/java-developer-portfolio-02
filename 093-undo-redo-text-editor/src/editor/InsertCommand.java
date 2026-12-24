// 093-InsertCommand.java
// Author: Furkan Yavuz Genç
// Description: Inserts text at a position.

package editor;

public record InsertCommand(int position, String text) implements EditCommand {

    @Override
    public void execute(TextBuffer buffer) {
        buffer.insert(position, text);
    }

    @Override
    public void undo(TextBuffer buffer) {
        buffer.delete(position, position + text.length());
    }

    @Override
    public int caretAfterExecute() {
        return position + text.length();
    }

    @Override
    public int caretAfterUndo() {
        return position;
    }

    @Override
    public String name() {
        return "Typing";
    }

    // Join single letters that directly follow each other. A new word starts a
    // new step, so undo removes one word at a time.
    @Override
    public EditCommand mergeWith(EditCommand next) {

        if (next instanceof InsertCommand(int nextPosition, String letter)
                && letter.length() == 1
                && nextPosition == position + text.length()
                && !text.endsWith("\n")
                && !(Character.isWhitespace(text.charAt(text.length() - 1))
                && !Character.isWhitespace(letter.charAt(0)))) {
            return new InsertCommand(position, text + letter);
        }

        return null;
    }
}
