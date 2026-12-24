# 077 – Sales Analytics with Custom Collectors

Creates business reports from sales data with collectors that the Java library does not have.

## Features

- Summary with median and 90th percentile
- Revenue shares, a region/channel table, a monthly trend and top lists
- 2,000 generated example sales, CSV import and export
- All collectors also work with parallel streams

## Custom Collectors

| Collector | Result |
|---|---|
| `summingMoney` | exact `BigDecimal` sum |
| `top(n, order)` | the n largest items without sorting everything |
| `percentile(p, value)` | median or any other percentile |
| `shares(group, amount)` | percentage of each group |
| `pivot(row, column, amount)` | two-dimensional table |

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `SalesAnalyticsApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out SalesAnalyticsApp
```

## What I Learned

- The four parts of a collector: supplier, accumulator, combiner and finisher
- Combining two results in one pass with `Collectors.teeing`
- Nesting collectors inside `groupingBy`
- Why parallel streams need a correct combiner
