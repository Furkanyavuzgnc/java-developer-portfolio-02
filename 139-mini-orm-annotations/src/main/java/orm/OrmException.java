// 139-OrmException.java
// Author: Furkan Yavuz Genç
// Description: A mistake in the mapping or a problem with the database.

package orm;

public class OrmException extends RuntimeException {

    public OrmException(String message) {
        super(message);
    }

    public OrmException(String message, Throwable cause) {
        super(message, cause);
    }
}
