// 132-RegexSyntaxException.java
// Author: Furkan Yavuz Genç
// Description: A mistake in a pattern, together with its position.

package regex;

public class RegexSyntaxException extends RuntimeException {

    private final int position;

    RegexSyntaxException(String message, int position) {
        super(message + " (position " + position + ")");
        this.position = position;
    }

    public int position() {
        return position;
    }
}
