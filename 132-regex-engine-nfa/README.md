# 132 – Regex Engine (NFA)

A regular expression engine written from scratch. It always needs a short time, even for patterns that block
other engines for years.

## Supported Syntax

| Syntax | Meaning |
|---|---|
| `abc` `.` `[a-z]` `[^a-z]` | Characters. A `]` inside of a set needs a backslash |
| `\d \w \s \D \W \S \n \t \r` | Known sets and special characters |
| `*` `+` `?` `{2}` `{2,}` `{2,5}` | Repetitions, with a following `?` as few as possible |
| `a\|b` | Alternatives |
| `(a)` `(?:a)` | Groups, with and without remembering the text |
| `^` `$` `\b` `\B` | Start, end, border of a word |

```java
Regex regex = Regex.compile("(\\w+)@(\\w+)\\.com");
regex.findAll("ann@mail.com, bob@test.com").forEach(match -> System.out.println(match.group(1)));
```

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `RegexApp`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

The menu can also show the automaton of a pattern. Run the tests with `mvn test`.

## How It Works

1. `Parser` converts the pattern to a syntax tree
2. `Compiler` converts the tree to an automaton with Thompson's construction
3. `Matcher` follows all possible ways at the same time, so it never has to go back

## Race

n times `a?` followed by n times `a`, tested with a text of n letters:

| n | This engine | java.util.regex |
|---|---|---|
| 5 | 0.03 ms | 0.002 ms |
| 17 | 0.1 ms | 3.4 ms |
| 21 | 0.2 ms | 64 ms |
| 25 | 0.3 ms | 1167 ms |

Each additional `a?` doubles the time in Java. For normal patterns `java.util.regex` is faster than this engine.

## Limits

References to groups (`\1`) and lookahead are not supported. They are not possible with this kind of
automaton. If something that can be empty is repeated, for example `(|a)*`, other engines may give a different
result.

## What I Learned

- Finite automata and Thompson's construction
- Why backtracking can need exponential time, and how servers are attacked with it (ReDoS)
- Priorities: how greedy and lazy repetitions work without going back
- Comparing thousands of random patterns with a known engine
