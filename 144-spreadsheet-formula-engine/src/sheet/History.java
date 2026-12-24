// 144-History.java
// Author: Furkan Yavuz Genç
// Description: Undo and redo for changes of the sheet.

package sheet;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;

public final class History {

    private final Sheet sheet;
    private final Deque<Map<Ref, String>> undo = new ArrayDeque<>();
    private final Deque<Map<Ref, String>> redo = new ArrayDeque<>();

    public History(Sheet sheet) {
        this.sheet = sheet;
    }

    public void change(Map<Ref, String> inputs) {
        undo.push(sheet.setAll(inputs));
        redo.clear();
    }

    public boolean undo() {
        return move(undo, redo);
    }

    public boolean redo() {
        return move(redo, undo);
    }

    private boolean move(Deque<Map<Ref, String>> from, Deque<Map<Ref, String>> to) {
        if (from.isEmpty()) {
            return false;
        }
        to.push(sheet.setAll(from.pop()));
        return true;
    }
}
