// 105-Sql.java
// Author: Furkan Yavuz Genç
// Description: The entry point of the library.

package sql;

public final class Sql {

    private Sql() {
    }

    public static Select select(String... columns) {
        return new Select(columns);
    }

    public static Insert insertInto(String table) {
        return new Insert(table);
    }

    public static Update update(String table) {
        return new Update(table);
    }

    public static Delete deleteFrom(String table) {
        return new Delete(table);
    }
}
