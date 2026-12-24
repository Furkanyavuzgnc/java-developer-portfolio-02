// 119-Scenario.java
// Author: Furkan Yavuz Genç
// Description: A text and a pattern for the benchmark.

package benchmark;

import java.util.List;
import java.util.Random;

public record Scenario(String title, String text, String pattern) {

    private static final String[] WORDS = {"the", "river", "small", "house", "garden", "and", "light", "morning",
            "over", "bridge", "with", "yellow", "window", "in", "a", "quiet", "street", "of", "old", "town"};

    // Each text shows a strength or a weakness of an algorithm.
    public static List<Scenario> all(int size) {

        Random random = new Random(119);
        String words = words(random, size);
        String genes = letters(random, size, "ACGT");

        return List.of(
                new Scenario("Words, short pattern", words, "town"),
                new Scenario("Words, long pattern", words,
                        words.substring(words.length() / 2, words.length() / 2 + 60)),
                new Scenario("Four letters, 12 characters", genes, genes.substring(size / 3, size / 3 + 12)),
                new Scenario("Four letters, 200 characters", genes, genes.substring(size / 3, size / 3 + 200)),
                new Scenario("Only a, matches everywhere", "a".repeat(size), "a".repeat(200)),
                new Scenario("Only a, pattern with b at the end", "a".repeat(size), "a".repeat(199) + "b"));
    }

    private static String words(Random random, int size) {
        StringBuilder text = new StringBuilder(size + 10);
        while (text.length() < size) {
            text.append(WORDS[random.nextInt(WORDS.length)]).append(' ');
        }
        return text.substring(0, size);
    }

    private static String letters(Random random, int size, String alphabet) {
        StringBuilder text = new StringBuilder(size);
        for (int i = 0; i < size; i++) {
            text.append(alphabet.charAt(random.nextInt(alphabet.length())));
        }
        return text.toString();
    }
}
