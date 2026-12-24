# 082 – Memory Card Game (JavaFX)

Turn over two cards at a time and find all pairs.

## Features

- Three board sizes with up to 15 pairs
- Cards turn with an animation, and matching cards jump
- Counts moves and time, and gives one to three stars
- All pictures are drawn with shapes, so no image files are needed

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `Launcher`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Start `Launcher`, not `MemoryGameApp`. JavaFX prints a warning because it is loaded from the classpath
instead of the module path. The game works normally.

## What I Learned

- Observable properties and bindings, so the labels update themselves
- Animations with `ScaleTransition`, `PauseTransition` and `Timeline`
- Keeping the rules (`memory.game`) separate from the view (`memory.ui`)
- Waiting without blocking the JavaFX thread
