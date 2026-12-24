// 067-ExpressionException.java
// Author: Furkan Yavuz Genç
// Description: Reports every problem in an expression with a message for the
// user.

package expression;

public class ExpressionException extends RuntimeException {

    public ExpressionException(String message) {
        super(message);
    }
}
