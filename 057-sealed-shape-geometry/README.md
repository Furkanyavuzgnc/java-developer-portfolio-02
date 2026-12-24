# 057 – Sealed Shape Geometry

A small geometry console that uses modern Java types to calculate areas and perimeters.

## Features

- Circles, rectangles, triangles, regular polygons and rings
- Recognizes special cases such as squares and right triangles
- Rejects impossible shapes, for example a triangle with sides 1, 2 and 5
- Lists all shapes sorted by area

## Structure

- `shapes` – the sealed `Shape` interface and its records
- `geometry` – calculations with pattern matching and the text parser

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `SealedShapeGeometryApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out SealedShapeGeometryApp
```

## Example

```
> triangle 3 4 5
Added:
  Right triangle 3.00, 4.00, 5.00            area       6.00   perimeter    12.00
```

## What I Learned

- Sealed interfaces and records with validation in the compact constructor
- Record patterns, nested patterns and guards (`when`)
- Why a `switch` without `default` is safer for sealed types
