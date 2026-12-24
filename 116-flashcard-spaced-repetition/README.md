# 116 – Flashcards with Spaced Repetition

Learn with cards that come back just before you would forget them.

## Features

- Decks and cards are stored in a SQLite database
- The SM-2 algorithm plans the next review of each card
- Every button shows when the card will come again
- Keyboard: space shows the answer, 1 to 4 rate it
- A few example cards are created at the first start

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `Launcher`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

The cards are stored in the file `flashcards.db` in the project folder.
Run the tests with `mvn test`. JavaFX may print a warning about the classpath at the start; it is harmless.

## The Algorithm

| Review | Pause |
|---|---|
| 1st success | 1 day |
| 2nd success | 6 days |
| later | last pause × ease factor (starts with 2.5) |

"Again" starts from the beginning. "Hard" makes the ease factor smaller and "Easy" makes it larger.

## What I Learned

- Implementing a well-known learning algorithm
- Separating model, storage and user interface
- Binding properties, so buttons are only active when they make sense
- Testing with a fixed date instead of the real one
