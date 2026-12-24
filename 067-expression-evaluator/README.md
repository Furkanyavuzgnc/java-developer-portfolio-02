# 067 – Expression Evaluator

An interactive calculator that understands complete math expressions.

## Features

- `+ - * / % ^`, parentheses, signs and the correct order of operations
- Functions such as `sqrt`, `sin`, `min` and `max`
- Variables, constants and the last result as `ans`
- `?` shows the postfix form of an expression
- Precise error messages instead of crashes

## How It Works

1. `Tokenizer` splits the text into tokens.
2. `ShuntingYard` changes them to postfix order with a stack.
3. `Calculator` calculates the postfix steps with a second stack.

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `ExpressionEvaluatorApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out ExpressionEvaluatorApp
```

## Example

```
> ? 1 + 2 * 3
Postfix: 1 2 3 * +

> x = 5
x = 5

> max(x, 2 ^ 3) - 1
7
```

## What I Learned

- Using stacks to solve a real problem
- Operator precedence and associativity
- The difference between a minus sign and a subtraction
- Sealed interfaces and pattern matching for tokens
