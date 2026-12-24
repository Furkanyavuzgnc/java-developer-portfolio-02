// 133-ConnectionFactory.java
// Author: Furkan Yavuz Genç
// Description: Opens a real connection to a database.

package pool;

import java.sql.Connection;
import java.sql.SQLException;

@FunctionalInterface
public interface ConnectionFactory {

    Connection open() throws SQLException;
}
