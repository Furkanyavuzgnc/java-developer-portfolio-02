// 093-TextBuffer.java
// Author: Furkan Yavuz Genç
// Description: The text of the editor. It only knows two basic operations:
// insert and delete.

package editor;

public class TextBuffer {

    private final StringBuilder text = new StringBuilder();

    public void insert(int position, String part) {
        text.insert(position, part);
    }

    // Delete a part and return it, so that it can be restored later.
    public String delete(int start, int end) {
        String removed = text.substring(start, end);
        text.delete(start, end);
        return removed;
    }

    public String substring(int start, int end) {
        return text.substring(start, end);
    }

    public int length() {
        return text.length();
    }

    @Override
    public String toString() {
        return text.toString();
    }
}
