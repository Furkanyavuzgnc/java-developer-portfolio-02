# 093 – Text Editor with Undo and Redo

A text editor in which every change is an object of the **Command** pattern.

## Features

- Unlimited undo (`Ctrl+Z`) and redo (`Ctrl+Y`) with a visible list of steps
- Typing is grouped into words, so undo does not remove single letters
- "Replace All" is undone in one step
- Opens and saves UTF-8 files, warns about unsaved changes

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `TextEditorApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out TextEditorApp
```

## The Pattern

```
EditCommand            execute() and undo()
 |-- InsertCommand
 |-- DeleteCommand     remembers the deleted text
 `-- CompositeCommand  several commands in one step

History                undo stack  <->  redo stack
```

The program does not store copies of the whole text. Each command only knows its own small change.

## What I Learned

- The Command pattern with two stacks
- Merging small commands
- Undoing a group of commands in reverse order
- Intercepting changes with a Swing `DocumentFilter`
