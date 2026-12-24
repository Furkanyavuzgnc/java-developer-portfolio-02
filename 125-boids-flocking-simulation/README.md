# 125 – Boids Flocking Simulation

Thousands of birds follow three simple rules. Without any leader, realistic flocks appear.

| Rule | Meaning |
|---|---|
| Separation | Do not come too close to others |
| Alignment | Fly in the same direction as your neighbours |
| Cohesion | Stay close to the middle of your neighbours |

## Features

- Sliders for the strength of each rule, the view radius and up to 5000 birds
- Hold the mouse button to scare the birds
- The color shows the direction of flight
- The world is a ring: birds that leave on one side come back on the other

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `BoidsApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out BoidsApp
```

Try it: set *Alignment* to zero and watch how the order disappears.

## What I Learned

- Emergent behaviour: complex results of simple rules
- A spatial grid that avoids millions of comparisons
- Calculating all new values first and changing them afterwards
- Using several processor cores without locks
