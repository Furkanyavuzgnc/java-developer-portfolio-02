// 144-FormulaException.java
// Author: Furkan Yavuz Genç
// Description: Something in a formula is wrong. It becomes the value of the
// cell.

package formula;

import sheet.Value;

public final class FormulaException extends RuntimeException {

    private final Value.Problem problem;

    FormulaException(String code, String message) {
        this(new Value.Problem(code, message));
    }

    FormulaException(Value.Problem problem) {
        super(problem.message());
        this.problem = problem;
    }

    static FormulaException syntax(String message) {
        return new FormulaException("#SYNTAX!", message);
    }

    static FormulaException value(String message) {
        return new FormulaException("#VALUE!", message);
    }

    public Value.Problem problem() {
        return problem;
    }
}
