# 126 – Fork/Join Image Filter

Six image filters that use all processor cores with the fork/join framework.

| Filter | Effect |
|---|---|
| blur | Gaussian blur in two passes |
| sharpen | Stronger details |
| emboss | Looks like pressed into metal |
| edges | Outlines (Sobel operator) |
| median | Removes single wrong pixels |
| gray | Shades of gray |

## Features

- Includes a sample image, so no own picture is necessary
- Benchmark that compares one thread with all processors
- Checks that both results are identical

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `ImageFilterApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out ImageFilterApp
```

## Example Results

Image with 2400 x 1600 pixels on a processor with 8 threads. Other computers have other results.

| Filter | 1 thread | 8 threads | Speedup |
|---|---|---|---|
| blur | 388 ms | 118 ms | 3.3x |
| sharpen | 156 ms | 44 ms | 3.6x |
| median | 1140 ms | 289 ms | 3.9x |
| gray | 22 ms | 9 ms | 2.6x |

## What I Learned

- `RecursiveAction`: splitting work until it is small enough
- Work stealing in a `ForkJoinPool`
- Separable filters: 34 instead of 289 calculations for each pixel
- Working with pixels directly instead of `getRGB` and `setRGB`
