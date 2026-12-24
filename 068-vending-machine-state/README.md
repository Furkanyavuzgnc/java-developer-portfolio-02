# 068 – Vending Machine with the State Pattern

A vending machine that behaves differently in every state: idle, has money, sold out or service.

## Features

- Accepts coins, sells products and returns change
- Only sells when the correct change is really available
- Refunds, sold out products and a service mode with refills and a report

## State Diagram

```
            coin                    buy (stock left)
  IDLE -------------> HAS MONEY ------------------------> IDLE
   |  <-------------      |
   |      cancel          +--- buy (last product) ------> SOLD OUT
   |                                                         |
   +---- service ----> SERVICE <------- service -------------+
                          |
                          +--- done ---> IDLE or SOLD OUT
```

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `VendingMachineApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out VendingMachineApp
```

## Example

```
[IDLE, credit 0.00] > coin 100
Credit: 1.00

[HAS MONEY, credit 1.00] > buy 1
Enjoy your Water! Returned coins: 1 x 0.20
```

## What I Learned

- The State pattern instead of long `if` chains
- Default methods that reject actions which are not allowed
- Giving change with limited coins by backtracking
- Storing money as whole cents
