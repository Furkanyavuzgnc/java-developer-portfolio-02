// 093-EditCommand.java
// Author: Furkan Yavuz Genç
// Description: A change of the text as an object. It can be executed and
// undone.

package editor;

public interface EditCommand {

    void execute(TextBuffer buffer);

    void undo(TextBuffer buffer);

    // Where the caret should be after executing and after undoing.
    int caretAfterExecute();

    int caretAfterUndo();

    // The name that is shown in the menu, for example "Undo Typing".
    String name();

    // Try to join the next command with this one. Fast typing then becomes
    // one step instead of one step for each letter.
    default EditCommand mergeWith(EditCommand next) {
        return null;
    }
}
