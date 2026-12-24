// 144-FormulaCopier.java
// Author: Furkan Yavuz Genç
// Description: Adapts the references when a formula is copied to another
// cell.

package formula;

public final class FormulaCopier {

    private FormulaCopier() {
    }

    // Copying =A1*$B$1 one row down gives =A2*$B$1. Everything else in the
    // formula stays exactly as it was typed.
    public static String copy(String input, int columns, int rows) {

        if (!input.startsWith("=")) {
            return input;
        }

        String formula = input.substring(1);
        StringBuilder result = new StringBuilder("=");
        int position = 0;

        try {
            for (Token token : Lexer.tokenize(formula)) {
                if (token.type() == Token.Type.REFERENCE) {
                    result.append(formula, position, token.start())
                            .append(CellReference.parse(token.text()).shift(columns, rows));
                    position = token.start() + token.text().length();
                }
            }
        } catch (FormulaException e) {
            // A wrong formula is copied without a change.
            return input;
        }

        return result.append(formula.substring(position)).toString();
    }
}
