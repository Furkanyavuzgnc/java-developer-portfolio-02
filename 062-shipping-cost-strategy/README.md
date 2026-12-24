# 062 – Shipping Cost Strategy

Compares delivery options for a parcel. Every option calculates its price with its own strategy.

## Features

- Flat rate, weight based, distance based and lambda strategies
- Volumetric weight for large but light parcels
- Extras that can be combined: surcharge, minimum price and free shipping
- Shows why an option is not available and finds the cheapest one

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `ShippingCostApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out ShippingCostApp
```

## Example

```
Real weight: 1 kg, volumetric weight: 14.40 kg
  Post Office        6.90
  Standard          22.50
  Express           39.38
  Regional          21.60
  Bike Courier   not available (only up to 15 km)
Cheapest: Post Office
```

## What I Learned

- The Strategy pattern: adding a new option without changing old code
- Functional interfaces with default methods
- Using `BigDecimal` and explicit rounding for money
- Finding ranges with `NavigableMap.floorEntry`
