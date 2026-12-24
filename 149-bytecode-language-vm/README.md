# 149 – Bytecode Compiler and Virtual Machine

Lumi is a small programming language. This project translates it to bytecode and executes it on its own virtual
machine, similar to Java itself.

```
fn counter() {
    let count = 0;
    return fn() { count = count + 1; return count; };
}

let next = counter();
next();
print("second call:", next());
```

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `LumiApp`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Without arguments, the interactive mode starts. Try `:run samples/tour.lumi`, `:run samples/benchmark.lumi` and
`:bytecode 1 + a * 3`. Run the tests with `mvn test`.

## The Language

- Numbers, texts, `true`, `false`, `nil`, lists and functions
- `let`, `if`, `else`, `while`, `for item in list`, `break`, `continue`, `fn`, `return`
- `+ - * / %`, comparisons, `and`, `or`, `not`
- Functions are values and remember the variables around them (closures)
- `print`, `len`, `push`, `pop`, `range`, `text`, `number`, `type`, `sqrt`, `floor`, `clock`

## From Text to Result

| Step | Class | Result for `1 + 2` |
|---|---|---|
| 1 | `Lexer` | `1`, `+`, `2` |
| 2 | `Parser` | A tree: `Binary(ADD, 1, 2)` |
| 3 | `Compiler` | Instructions: `CONSTANT 1`, `CONSTANT 2`, `ADD` |
| 4 | `Machine` | A stack: `[1]`, `[1, 2]`, `[3]` |

In this example, the compiler even calculates the 3 itself (constant folding).

## What I Learned

- How compilers and virtual machines work together
- Local variables as places on a stack
- Moving captured variables from the stack to an object
- Error messages with line numbers and a call trace
