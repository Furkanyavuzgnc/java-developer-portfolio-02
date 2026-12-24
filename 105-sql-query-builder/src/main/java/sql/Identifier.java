// 105-Identifier.java
// Author: Furkan Yavuz Genç
// Description: Checks the names of tables and columns. Databases do not
// accept parameters for names, so only harmless characters are allowed.

package sql;

import java.util.regex.Pattern;

final class Identifier {

    private static final String NAME = "[A-Za-z_][A-Za-z0-9_]*";

    private static final Pattern TABLE = Pattern.compile(NAME + "( AS " + NAME + ")?");

    // name, table.name, table.* or a function such as COUNT(*) and SUM(a.b)
    private static final Pattern COLUMN = Pattern.compile("(" + NAME + "\\.)?(" + NAME + "|\\*)");
    private static final Pattern SELECTED = Pattern.compile("(" + COLUMN.pattern()
            + "|(COUNT|SUM|AVG|MIN|MAX)\\((DISTINCT )?" + COLUMN.pattern() + "\\))( AS " + NAME + ")?");

    private Identifier() {
    }

    static String table(String name) {
        return check(TABLE, name, "table");
    }

    static String column(String name) {
        return check(COLUMN, name, "column");
    }

    // A column, a function or both with an alias.
    static String selected(String name) {
        return check(SELECTED, name, "selected column");
    }

    private static String check(Pattern pattern, String name, String kind) {
        if (name == null || !pattern.matcher(name).matches()) {
            throw new IllegalArgumentException("This is not a valid " + kind + ": " + name);
        }
        return name;
    }
}
