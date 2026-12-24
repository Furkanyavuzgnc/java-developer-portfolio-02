# 081 – Expense Approval Chain

Sends expense requests through a chain of checks and people until somebody decides.
The project demonstrates the **Chain of Responsibility** pattern.

## The Chain

```
Receipt check -> Budget check -> Team Lead -> Department Manager -> Finance Director
                                  up to 500      up to 5000           up to 25000
```

Each link either decides or passes the request on. If nobody may decide, the request is rejected.

## Features

- Automatic checks for receipts and yearly budgets
- Personal limits, and nobody can approve their own expenses
- Shows the complete way of every request
- History and remaining budgets

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `ExpenseApprovalApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out ExpenseApprovalApp
```

## Example

```
#3 Ege, Laptop, 2400
   Receipt check: passed on
   Budget check: passed on
   Team Lead: passed on
   Department Manager: APPROVED
```

## What I Learned

- The Chain of Responsibility pattern
- Keeping the common flow in an abstract class
- Why the order of the links matters
- Changing state only after the final decision
