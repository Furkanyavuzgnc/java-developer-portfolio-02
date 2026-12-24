// 110-JsonException.java
// Author: Furkan Yavuz Genç
// Description: Reports a mistake together with its position in the text.

package json;

public class JsonException extends RuntimeException {

    private final int line;
    private final int column;

    JsonException(String message, int line, int column) {
        super("Line " + line + ", column " + column + ": " + message);
        this.line = line;
        this.column = column;
    }

    public int line() {
        return line;
    }

    public int column() {
        return column;
    }
}
