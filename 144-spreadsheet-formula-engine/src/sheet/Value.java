// 144-Value.java
// Author: Furkan Yavuz Genç
// Description: The result of a cell.

package sheet;

import java.math.BigDecimal;
import java.math.MathContext;

public sealed interface Value {

    record Num(double value) implements Value {

        // 0.1 + 0.2 is shown as 0.3 and not as 0.30000000000000004.
        @Override
        public String toString() {
            if (value == Math.rint(value) && Math.abs(value) < 1e15) {
                return String.valueOf((long) value);
            }
            BigDecimal rounded = new BigDecimal(value).round(new MathContext(12)).stripTrailingZeros();
            return Math.abs(value) >= 1e15 || Math.abs(value) < 1e-6 ? rounded.toString() : rounded.toPlainString();
        }
    }

    record Text(String value) implements Value {

        @Override
        public String toString() {
            return value;
        }
    }

    record Logical(boolean value) implements Value {

        @Override
        public String toString() {
            return value ? "TRUE" : "FALSE";
        }
    }

    record Blank() implements Value {

        @Override
        public String toString() {
            return "";
        }
    }

    // code: shown in the cell, message: the explanation for the user
    record Problem(String code, String message) implements Value {

        @Override
        public String toString() {
            return code;
        }
    }

    Value BLANK = new Blank();
}
