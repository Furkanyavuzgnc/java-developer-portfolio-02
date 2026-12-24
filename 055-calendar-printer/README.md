# 055 – Calendar Printer

A console calendar that prints months and years and calculates with dates.

## Features

- Month and year view with Monday or Sunday as the first day
- Yearly and single holidays, marked with `*`
- Difference between two dates in years, months, weeks and days
- Counts workdays or finds a deadline while skipping weekends and holidays

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `CalendarPrinterApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out CalendarPrinterApp
```

## Example

```
         May 2026
 Mo  Tu  We  Th  Fr  Sa  Su
                  1*  2   3
  4   5   6   7   8   9  10
```

## What I Learned

- `LocalDate`, `YearMonth`, `MonthDay`, `Period` and `ChronoUnit`
- Why a period of months is different from a number of days
- Placing days in a grid with an offset
- Joining text blocks side by side
