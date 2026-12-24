# 059 – Text Adventure Game

"The Lost Crown" is a small text adventure. Explore a ruined castle, solve two obstacles
and bring the crown back to the gate before your lantern runs out of oil.

## Features

- Seven connected rooms, five items, dark rooms and locked paths
- Understands short and natural commands: `n`, `go north`, `take the lantern`
- A move limit for the lantern

## Structure

- `Game` – rules and player state
- `GameWorld` – builds the map
- `Room`, `Item`, `Direction` – the world
- `Command` – understands the input

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `TextAdventureGameApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out TextAdventureGameApp
```

## Example

```
> take the lantern
You take the lantern.

> n
--- Courtyard ---
Grass grows between the stones. A dry well is in the middle.
Exits: north, east, south, west
```

<details>
<summary>Solution (spoiler)</summary>

`take lantern`, `n`, `e`, `take rope`, `use rope`, `s`, `take key`, `n`, `w`, `n`,
`use key`, `n`, `take crown`, `s`, `s`, `s`

</details>

## What I Learned

- Connecting objects to build a graph of rooms
- Enums with fields, `EnumMap` and `EnumSet`
- Parsing simple commands
- Keeping game rules separate from input and output
