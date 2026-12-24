# 115 – Mandelbrot Explorer

Explore the famous fractal in a JavaFX window, up to a magnification of more than ten trillion.

## Features

- Zoom with the mouse wheel and move by dragging
- Right click shows the Julia set that belongs to the point
- A rough picture appears immediately, the exact one follows
- Uses all processor cores and stops calculating pictures that are no longer needed
- Smooth colors, four palettes and a list of interesting places

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `Launcher`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Run the tests with `mvn test`. JavaFX may print a warning about the classpath at the start; it is harmless.

## Limits

A `double` has about 16 digits. Close to the maximum zoom, the picture becomes inexact.

## What I Learned

- Calculating with complex numbers
- Parallel streams and why the rows need no locks
- Keeping the window responsive with a background thread and cancellation
- Converting between pixels and coordinates
