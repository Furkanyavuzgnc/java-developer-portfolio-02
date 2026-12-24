// 097-DaoException.java
// Author: Furkan Yavuz Genç
// Description: Hides the checked SQLException from the rest of the program.

package catalog.dao;

public class DaoException extends RuntimeException {

    public DaoException(String message, Throwable cause) {
        super(message, cause);
    }
}
