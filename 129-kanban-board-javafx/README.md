# 129 – Kanban Board

Organize tasks in three columns with drag and drop.

## Features

- Drag cards between columns or to another place in the same column
- Double click or Enter edits a task, Delete removes it, right click opens a menu
- Search in titles and descriptions
- Colors show the priority
- Every change is saved immediately in `board.txt`; a damaged file is never overwritten

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `Launcher`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Run the tests with `mvn test`. JavaFX may print a warning about the classpath at the start; it is harmless.

## Structure (MVVM)

| Part | Task |
|---|---|
| Model | `Task`, `Column` and `Priority`, the data |
| ViewModel | `BoardViewModel`, state and logic without any window |
| View | `BoardView`, `ColumnView`, `TaskCell`, only display and input |

The view observes the lists and properties of the view model. No code is necessary to update the window.

## What I Learned

- The MVVM pattern with JavaFX properties and bindings
- Drag and drop with a custom list cell
- Filtering lists without changing them
- Testing the logic of a user interface without a window
