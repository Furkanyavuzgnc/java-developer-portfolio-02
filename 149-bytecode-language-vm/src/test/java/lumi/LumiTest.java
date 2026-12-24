// 149-LumiTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the language with small programs and random
// expressions.

package lumi;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LumiTest {

    // Runs the program with and without optimization.
    private static String output(String source) {
        List<String> optimized = new ArrayList<>();
        List<String> plain = new ArrayList<>();
        new Lumi(optimized::add).run(source);
        new Lumi(plain::add, false).run(source);
        assertEquals(plain, optimized);
        return String.join("|", optimized);
    }

    private static String error(String source) {
        return assertThrows(LumiException.class, () -> output(source)).getMessage();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '~', textBlock = """
            1 + 2 * 3 ~ 7
            (1 + 2) * 3 ~ 9
            10 - 3 - 2 ~ 5
            7 % 4 * 2 ~ 6
            -2 * -3 ~ 6
            1 / 4 ~ 0.25
            1 < 2 == true ~ true
            not 1 == 2 ~ false
            not nil ~ true
            "a" + 1 + 2 ~ a12
            1 + 2 + "a" ~ 3a
            nil and boom ~ nil
            0 and 2 ~ 2
            nil or "x" ~ x
            1 or boom ~ 1
            [1, "a", nil, [true]] ~ [1, "a", nil, [true]]
            [1, 2, 3][1] ~ 2
            "abc"[2] ~ c
            "a" == "a" ~ true
            [] == [] ~ false
            len("four") ~ 4
            number(" 12.5 ") + 1 ~ 13.5
            number("x") ~ nil
            type(print) ~ function
            fn(a, b) { return a * b }(6, 7) ~ 42
            100000000000000000000 ~ 1.0E20
            0.1 + 0.2 ~ 0.30000000000000004
            """)
    void calculatesExpressions(String expression, String expected) {
        assertEquals(expected, output("print(" + expression + ");"));
    }

    @Test
    void blocksHaveTheirOwnVariables() {
        assertEquals("3|2|1", output("""
                let a = 1;
                {
                    let a = 2;
                    { let a = 3; print(a); }
                    print(a);
                }
                print(a);
                """));
        assertEquals("1", output("let a = 1; { let a = a; print(a); }"));
    }

    @Test
    void closuresShareAndKeepVariables() {
        assertEquals("1|2|10|11", output("""
                let get; let set;
                fn make() {
                    let value = 1;
                    get = fn() { return value };
                    set = fn(x) { value = x };
                    print(get());
                    value = 2;
                    print(get());
                }
                make();
                set(10);
                print(get());
                set(get() + 1);
                print(get());
                """));
        // Over several functions, also when the outer ones have ended
        assertEquals("abcd", output("""
                fn f(a) { return fn(b) { return fn(c) { return fn(d) { return a + b + c + d } } } }
                print(f("a")("b")("c")("d"));
                """));
    }

    @Test
    void everyRoundOfALoopHasItsOwnVariable() {
        assertEquals("[0, 1, 4]|3", output("""
                let functions = [];
                for i in range(0, 3) {
                    let square = i * i;
                    push(functions, fn() { return square });
                }
                let results = [];
                for f in functions { push(results, f()); }
                print(results);
                let count = 0;
                let seen;
                while count < 3 { let c = count; seen = fn() { return c + 1 }; count = count + 1; }
                print(seen());
                """));
    }

    @Test
    void breakAndContinueCleanTheStack() {
        assertEquals("1|3|5|end 7|x-y", output("""
                fn test() {
                    let before = "x";
                    let last = nil;
                    for i in range(0, 100) {
                        let even = i % 2 == 0;
                        if even { let unused = i; continue; }
                        { let deep = fn() { return i }; if i > 6 { last = deep; break; } }
                        let j = 0;
                        while true { let k = j; j = j + 1; if k > 3 { break; } }
                        print(i);
                    }
                    let after = "y";
                    print("end", last());
                    print(before + "-" + after);
                }
                test();
                """));
    }

    @Test
    void functionsCanBeRecursive() {
        assertEquals("true|120|50000", output("""
                fn even(n) { if n == 0 { return true } return odd(n - 1) }
                fn odd(n) { if n == 0 { return false } return even(n - 1) }
                print(even(1000));
                {
                    fn factorial(n) { if n < 2 { return 1 } return n * factorial(n - 1) }
                    print(factorial(5));
                }
                fn depth(n) { if n == 0 { return 0 } return 1 + depth(n - 1) }
                print(depth(50000));
                """));
    }

    @Test
    void listsCanBeChanged() {
        assertEquals("[1, 9, 3, 4]|4|[...]", output("""
                let list = [1, 2, 3];
                list[1] = 9;
                push(list, 4);
                print(list);
                print(pop(list));
                let own = [];
                push(own, own);
                print(own[0] == own and "[...]");
                """));
        assertEquals("[[...]]", output("let own = []; push(own, own); print(own);"));
        // The list grows while the loop is running.
        assertEquals("3", output("let l = [1]; for x in l { if len(l) < 3 { push(l, x); } } print(len(l));"));
    }

    @Test
    void reportsErrorsWithLineAndCalls() {
        assertEquals("""
                Cannot add nil and number.
                  in inner, line 2
                  in outer, line 5
                  in program, line 7""", error("""
                fn inner(x) {
                    return x + 1;
                }
                fn outer() {
                    return inner(nil);
                }
                outer();
                """));
        assertTrue(error("fn f() { f(); } f();").startsWith("Too many nested calls.\n  in f, line 1"));
        assertTrue(error("print(1 / 0);").startsWith("Division by zero."));
        assertTrue(error("missing;").startsWith("The variable missing does not exist."));
        assertTrue(error("missing = 1;").startsWith("The variable missing does not exist."));
        assertTrue(error("[1][1];").startsWith("The position 1 does not exist. The length is 1."));
        assertTrue(error("[1][0.5];").startsWith("The position 0.5 does not exist."));
        assertTrue(error("3();").startsWith("A number cannot be called."));
        assertTrue(error("len(1, 2);").startsWith("len needs 1 arguments, but got 2."));
        assertTrue(error("for x in 5 { }").startsWith("for needs a list or a text, not number."));
        assertTrue(error("let s = \"ab\"; s[0] = 1;").startsWith("A text cannot be changed."));
        assertTrue(error("let s = \"ab\"; while true { s = s + s; }").startsWith("The text is too long."));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '~', textBlock = """
            let = 3; ~ Line 1: Expected a name but found =
            print(1 ~ Line 1: Expected , but found end of the program
            1 + ; ~ Line 1: Unexpected: ;
            { let a; let a; } ~ Line 1: The variable a already exists.
            fn f(a, a) { } ~ Line 1: The parameter a exists twice.
            break; ~ Line 1: break is only possible in a loop.
            while true { fn() { break; }; } ~ Line 1: break is only possible in a loop.
            return 1; ~ Line 1: return is only possible in a function.
            1 = 2; ~ Line 1: It is not possible to assign a value here.
            let a = 1; (a) = 2; ~ Line 1: It is not possible to assign a value here.
            "abc ~ Line 1: A quotation mark is missing.
            1 @ 2; ~ Line 1: Unexpected character: @
            if true { ~ Line 1: Expected } but found the end of the program.
            1 2; ~ Line 1: Expected ; but found 2
            """)
    void reportsSyntaxErrors(String source, String message) {
        assertEquals(message, error(source));
    }

    @Test
    void deeplyNestedProgramsDoNotCrashTheCompiler() {
        assertTrue(error("(".repeat(100_000)).contains("nested too deeply"));
        assertTrue(error("-".repeat(100_000) + "1;").contains("nested too deeply"));
        assertTrue(error("{".repeat(100_000)).contains("nested too deeply"));
        assertTrue(error("1" + "+1".repeat(100_000) + ";").contains("too long"));
        assertEquals("1001", output("print(1" + "+1".repeat(1_000) + ");"));
    }

    @Test
    void theInteractiveModeKeepsVariablesAfterErrors() {
        Lumi lumi = new Lumi(_ -> {
        });
        lumi.run("let a = 1; fn next() { a = a + 1; return a; }");
        assertThrows(LumiException.class, () -> lumi.run("{ let b = 5; next(); nil + 1; }"));
        assertEquals("3", lumi.run("next()"));
        assertEquals("4", lumi.run("a + 1;"));
    }

    @Test
    void constantsAreCalculatedByTheCompiler() {
        String code = new Lumi(_ -> {
        }).disassemble("60 * 60 * 24;");
        assertTrue(code.contains("(86400)"), code);
        assertFalse(code.contains("MULTIPLY"), code);
        assertTrue(new Lumi(_ -> {
        }).disassemble("1 / 0;").contains("DIVIDE"));
    }

    // Builds random expressions and calculates the expected value at the same
    // time. Variables of all kinds are included.
    @Test
    void randomExpressionsGiveTheCorrectResult() {
        Random random = new Random(149);
        for (int i = 0; i < 3_000; i++) {
            StringBuilder text = new StringBuilder();
            double expected = expression(random, 5, text);
            String result = output("let g = 3; fn outer(c) { return fn(p) { let l = 5; return "
                    + text + "; }; } print(outer(7)(4));");
            assertEquals(Values.toText(expected), result, text.toString());
        }
    }

    private static double expression(Random random, int depth, StringBuilder text) {

        if (depth == 0 || random.nextInt(6) == 0) {
            int kind = random.nextInt(5);
            text.append(List.of("g", "c", "p", "l", "2").get(kind));
            return List.of(3.0, 7.0, 4.0, 5.0, 2.0).get(kind);
        }

        text.append('(');
        double left = expression(random, depth - 1, text);
        double result;

        switch (random.nextInt(5)) {
            case 0 -> {
                text.append(" + ");
                result = left + expression(random, depth - 1, text);
            }
            case 1 -> {
                text.append(" - ");
                result = left - expression(random, depth - 1, text);
            }
            case 2 -> {
                text.append(" * ");
                result = left * expression(random, depth - 1, text);
            }
            case 3 -> {
                text.append(" < 5 and ");
                double right = expression(random, depth - 1, text);
                text.append(" or ");
                double other = expression(random, depth - 1, text);
                result = left < 5 ? right : other;
            }
            default -> {
                text.append(" + -");
                result = left + -expression(random, depth - 1, text);
            }
        }

        text.append(')');
        return result;
    }
}
