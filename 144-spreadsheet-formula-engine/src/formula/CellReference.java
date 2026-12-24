// 144-CellReference.java
// Author: Furkan Yavuz Genç
// Description: A reference as it is written: A1, $A1, A$1 or $A$1. The
// dollar sign means "do not adapt when copying".

package formula;

import sheet.Ref;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

record CellReference(int column, int row, boolean fixedColumn, boolean fixedRow) {

    private static final Pattern FORMAT = Pattern.compile("(\\$?)([A-Z]+)(\\$?)(\\d+)");

    static CellReference parse(String text) {

        Matcher matcher = FORMAT.matcher(text);

        if (!matcher.matches() || matcher.group(2).length() > 1 || matcher.group(4).length() > 6
                || !Ref.exists(matcher.group(2).charAt(0) - 'A', Integer.parseInt(matcher.group(4)) - 1)) {
            throw new FormulaException("#REF!", "The cell " + text + " does not exist.");
        }

        return new CellReference(matcher.group(2).charAt(0) - 'A', Integer.parseInt(matcher.group(4)) - 1,
                !matcher.group(1).isEmpty(), !matcher.group(3).isEmpty());
    }

    Ref ref() {
        return new Ref(column, row);
    }

    String shift(int columns, int rows) {
        int newColumn = fixedColumn ? column : column + columns;
        int newRow = fixedRow ? row : row + rows;
        if (!Ref.exists(newColumn, newRow)) {
            return "#REF!";
        }
        return (fixedColumn ? "$" : "") + (char) ('A' + newColumn) + (fixedRow ? "$" : "") + (newRow + 1);
    }
}
