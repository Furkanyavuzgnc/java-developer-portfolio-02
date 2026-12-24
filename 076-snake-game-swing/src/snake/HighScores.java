// 076-HighScores.java
// Author: Furkan Yavuz Genç
// Description: Keeps the five best scores in a text file.

package snake;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class HighScores {

    private static final int MAX_ENTRIES = 5;

    public record Entry(String name, int score) {
    }

    private final Path file;
    private final List<Entry> entries = new ArrayList<>();

    public HighScores(Path file) {
        this.file = file;
        load();
    }

    public List<Entry> entries() {
        return List.copyOf(entries);
    }

    public boolean isHighScore(int score) {
        return score > 0 && (entries.size() < MAX_ENTRIES || score > entries.getLast().score());
    }

    public void add(String name, int score) {

        // The semicolon separates the values in the file.
        String safeName = name.replace(';', ' ').strip();
        entries.add(new Entry(safeName.isEmpty() ? "Player" : safeName, score));
        sortAndCut();
        save();
    }

    private void sortAndCut() {

        entries.sort(Comparator.comparingInt(Entry::score).reversed());

        while (entries.size() > MAX_ENTRIES) {
            entries.removeLast();
        }
    }

    private void load() {

        if (!Files.exists(file)) {
            return;
        }

        try {
            for (String line : Files.readAllLines(file)) {

                String[] parts = line.split(";");

                // Ignore lines that somebody has damaged.
                if (parts.length == 2 && parts[1].matches("\\d{1,8}")) {
                    entries.add(new Entry(parts[0], Integer.parseInt(parts[1])));
                }
            }

            sortAndCut();
        } catch (IOException e) {
            System.err.println("The high scores could not be read: " + e.getMessage());
        }
    }

    private void save() {

        try {
            Files.write(file, entries.stream().map(entry -> entry.name() + ";" + entry.score()).toList());
        } catch (IOException e) {
            System.err.println("The high scores could not be saved: " + e.getMessage());
        }
    }
}
