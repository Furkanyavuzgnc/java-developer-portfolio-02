// 140-InvalidBlockException.java
// Author: Furkan Yavuz Genç
// Description: A block or a transaction breaks the rules.

package chain;

public class InvalidBlockException extends Exception {

    InvalidBlockException(String message) {
        super(message);
    }
}
