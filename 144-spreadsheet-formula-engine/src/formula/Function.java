// 144-Function.java
// Author: Furkan Yavuz Genç
// Description: All functions that can be used in formulas.

package formula;

import sheet.Value;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public enum Function {

    SUM(1, 255) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            return Evaluator.number(sum(numbers(evaluator, arguments)));
        }
    },

    AVERAGE(1, 255) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            List<Double> numbers = numbers(evaluator, arguments);
            if (numbers.isEmpty()) {
                throw new FormulaException("#DIV/0!", "There are no numbers.");
            }
            return Evaluator.number(sum(numbers) / numbers.size());
        }
    },

    MIN(1, 255) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            return new Value.Num(numbers(evaluator, arguments).stream().min(Double::compare).orElse(0.0));
        }
    },

    MAX(1, 255) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            return new Value.Num(numbers(evaluator, arguments).stream().max(Double::compare).orElse(0.0));
        }
    },

    COUNT(1, 255) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            return new Value.Num(numbers(evaluator, arguments).size());
        }
    },

    // COUNTIF(A1:A9, ">10")
    COUNTIF(2, 2) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            Value condition = evaluator.value(arguments.get(1));
            return new Value.Num(evaluator.values(range(arguments.get(0))).stream()
                    .filter(value -> matches(value, condition)).count());
        }
    },

    // SUMIF(A1:A9, "food", B1:B9): where is "food" in A? Add the numbers in B.
    SUMIF(2, 3) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            Value condition = evaluator.value(arguments.get(1));
            List<Value> tested = evaluator.values(range(arguments.get(0)));
            List<Value> added = evaluator.values(range(arguments.getLast() == arguments.get(1)
                    ? arguments.get(0) : arguments.getLast()));
            if (tested.size() != added.size()) {
                throw FormulaException.value("Both ranges must have the same size.");
            }
            double sum = 0;
            for (int i = 0; i < tested.size(); i++) {
                if (matches(tested.get(i), condition) && added.get(i) instanceof Value.Num(var number)) {
                    sum += number;
                }
            }
            return Evaluator.number(sum);
        }
    },

    // VLOOKUP("apple", A1:C9, 3): find the row with "apple" in the first
    // column and return the value of the third column.
    VLOOKUP(3, 3) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            Value wanted = evaluator.value(arguments.get(0));
            Expression.Range table = range(arguments.get(1));
            int column = (int) evaluator.number(arguments.get(2));
            if (column < 1 || column > table.columns()) {
                throw new FormulaException("#REF!", "The table does not have a column " + column + ".");
            }
            List<Value> values = evaluator.values(table);
            for (int i = 0; i < values.size(); i += table.columns()) {
                if (!(values.get(i) instanceof Value.Blank) && Evaluator.compare("=", values.get(i), wanted)) {
                    return values.get(i + column - 1);
                }
            }
            throw new FormulaException("#N/A", "\"" + wanted + "\" was not found.");
        }
    },

    // Only the chosen part is calculated: IF(A1=0, 0, 10/A1) never fails.
    IF(2, 3) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            if (evaluator.logical(arguments.get(0))) {
                return evaluator.value(arguments.get(1));
            }
            return arguments.size() == 3 ? evaluator.value(arguments.get(2)) : new Value.Logical(false);
        }
    },

    IFERROR(2, 2) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            try {
                return evaluator.value(arguments.get(0));
            } catch (FormulaException e) {
                return evaluator.value(arguments.get(1));
            }
        }
    },

    AND(1, 255) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            return new Value.Logical(arguments.stream().allMatch(evaluator::logical));
        }
    },

    OR(1, 255) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            return new Value.Logical(arguments.stream().anyMatch(evaluator::logical));
        }
    },

    NOT(1, 1) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            return new Value.Logical(!evaluator.logical(arguments.getFirst()));
        }
    },

    // BigDecimal.valueOf uses the short form of a number, so 1.005 is rounded
    // to 1.01 as everybody expects.
    ROUND(1, 2) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            int digits = arguments.size() == 2 ? (int) evaluator.number(arguments.get(1)) : 0;
            if (Math.abs(digits) > 15) {
                throw new FormulaException("#NUM!", "At most 15 digits are possible.");
            }
            return Evaluator.number(BigDecimal.valueOf(evaluator.number(arguments.getFirst()))
                    .setScale(digits, RoundingMode.HALF_UP).doubleValue());
        }
    },

    ABS(1, 1) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            return new Value.Num(Math.abs(evaluator.number(arguments.getFirst())));
        }
    },

    SQRT(1, 1) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            return Evaluator.number(Math.sqrt(evaluator.number(arguments.getFirst())));
        }
    },

    LEN(1, 1) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            return new Value.Num(evaluator.value(arguments.getFirst()).toString().length());
        }
    },

    UPPER(1, 1) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            return new Value.Text(evaluator.value(arguments.getFirst()).toString().toUpperCase(Locale.ROOT));
        }
    },

    LOWER(1, 1) {
        @Override
        Value call(Evaluator evaluator, List<Expression> arguments) {
            return new Value.Text(evaluator.value(arguments.getFirst()).toString().toLowerCase(Locale.ROOT));
        }
    };

    private static final Pattern CONDITION = Pattern.compile("(<=|>=|<>|<|>|=)(.*)", Pattern.DOTALL);

    private final int minimum;
    private final int maximum;

    Function(int minimum, int maximum) {
        this.minimum = minimum;
        this.maximum = maximum;
    }

    // The arguments are not calculated yet, because IF needs only one part.
    abstract Value call(Evaluator evaluator, List<Expression> arguments);

    int minimum() {
        return minimum;
    }

    int maximum() {
        return maximum;
    }

    static Function find(String name) {
        try {
            return valueOf(name);
        } catch (IllegalArgumentException e) {
            throw new FormulaException("#NAME?", "There is no function with the name " + name + ".");
        }
    }

    // Texts and empty cells inside of a range are ignored. This way, a column
    // can have a title.
    private static List<Double> numbers(Evaluator evaluator, List<Expression> arguments) {
        List<Double> result = new ArrayList<>();
        for (Expression argument : arguments) {
            if (argument instanceof Expression.Range range) {
                for (Value value : evaluator.values(range)) {
                    if (value instanceof Value.Num(var number)) {
                        result.add(number);
                    }
                }
            } else if (argument instanceof Expression.Cell) {
                if (evaluator.value(argument) instanceof Value.Num(var number)) {
                    result.add(number);
                }
            } else {
                result.add(evaluator.number(argument));
            }
        }
        return result;
    }

    private static double sum(List<Double> numbers) {
        double sum = 0;
        for (double number : numbers) {
            sum += number;
        }
        return sum;
    }

    private static Expression.Range range(Expression expression) {
        return switch (expression) {
            case Expression.Range range -> range;
            case Expression.Cell(var ref) -> new Expression.Range(List.of(ref), 1);
            default -> throw FormulaException.value("A range like A1:A9 is necessary here.");
        };
    }

    // 5 or "apple" means equal, ">10" or "<>apple" contains an operator.
    private static boolean matches(Value value, Value condition) {

        String operator = "=";
        Value wanted = condition;

        if (condition instanceof Value.Text(var text)) {
            Matcher matcher = CONDITION.matcher(text);
            if (matcher.matches()) {
                operator = matcher.group(1);
                text = matcher.group(2);
            }
            wanted = text.matches("-?\\d+(\\.\\d+)?") ? new Value.Num(Double.parseDouble(text)) : new Value.Text(text);
        }

        // "<5" must not count texts or empty cells.
        if (value.getClass() != wanted.getClass()) {
            return operator.equals("<>");
        }

        return Evaluator.compare(operator, value, wanted);
    }
}
