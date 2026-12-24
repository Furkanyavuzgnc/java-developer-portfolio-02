# 056 – Classic Cipher Toolkit

A console tool that encrypts text with three historical ciphers and breaks one of them.

## Features

- Caesar, Vigenere and Atbash ciphers behind one `Cipher` interface
- Keeps upper and lower case, spaces and punctuation
- Breaks Caesar texts without the key by using letter frequencies
- Prints a letter frequency chart

> These ciphers are easy to break. They are for learning, not for protecting real data.

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `CipherToolkitApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out CipherToolkitApp
```

## Example

```
Encrypted text: Wkh txlfn eurzq ira mxpsv ryhu wkh odcb grj
  shift 3: The quick brown fox jumps over the lazy dog
```

## What I Learned

- Programming against an interface
- Character arithmetic and `Math.floorMod`
- Frequency analysis with a chi-squared score
- Why a small key space makes a cipher weak
