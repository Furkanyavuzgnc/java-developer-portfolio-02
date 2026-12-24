# 079 – Trie Autocomplete

A small text editor that suggests words while you type. The suggestions come from a prefix tree (trie).

## Features

- Suggestions sorted by how often a word is used
- Learns from your text, from text files and from the words you accept
- `Tab` accepts a word, `Ctrl+Up` and `Ctrl+Down` change the selection

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `TrieAutocompleteApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out TrieAutocompleteApp
```

## How the Trie Works

```
root - p - r - o - g - r - a - m        "program"
                             |
                             m - e - r  "programmer"
                             |
                             i - n - g  "programming"
```

Words with the same beginning share one path. Every node also knows the best weight below it.
The search can therefore open the most promising branch first and stop early.

## What I Learned

- Building, searching and cleaning up a tree
- Best-first search with a priority queue
- Reacting to the caret in a Swing text area
- Reading large files line by line
