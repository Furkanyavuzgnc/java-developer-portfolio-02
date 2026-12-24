# 109 – Image Steganography

Hides a text message inside a picture. The changed picture looks exactly the same.

## How It Works

Every pixel has a red, green and blue value from 0 to 255. The program stores one bit of the message
in the lowest bit of such a value, so a color changes by at most 1.

```
red   200 = 11001000   + bit 1  ->  11001001 = 201
```

A key decides the order in which the color values are used. It is not an encryption:
encrypt secret messages before hiding them.

## Features

- Message with length and checksum: a wrong key or a changed image is noticed
- Includes a sample image, so no own picture is necessary
- Compares two images and makes the lowest bits visible

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `SteganographyApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out SteganographyApp
```

Only PNG files are written, because JPEG changes the colors. Transparent areas are not kept.

## What I Learned

- Reading and writing single bits
- Working with `BufferedImage` and `ImageIO`
- A pseudo-random permutation that needs no memory (Feistel network)
- The difference between hiding and encrypting
