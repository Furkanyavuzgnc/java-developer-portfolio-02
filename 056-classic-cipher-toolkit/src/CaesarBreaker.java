// 056-CaesarBreaker.java
// Author: Furkan Yavuz Genç
// Description: Breaks the Caesar cipher without the key by comparing letter
// frequencies with typical English text.

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class CaesarBreaker {

    // Typical percentage of the letters A to Z in English text.
    private static final double[] ENGLISH = {
            8.17, 1.49, 2.78, 4.25, 12.70, 2.23, 2.02, 6.09, 6.97, 0.15, 0.77, 4.03, 2.41,
            6.75, 7.51, 1.93, 0.10, 5.99, 6.33, 9.06, 2.76, 0.98, 2.36, 0.15, 1.97, 0.07};

    // A lower score means that the text looks more like English.
    public record Guess(int shift, double score, String text) {
    }

    // Try all 26 shifts and sort them from most to least likely.
    public static List<Guess> guess(String encrypted) {

        List<Guess> guesses = new ArrayList<>();

        for (int shift = 0; shift < Cipher.ALPHABET_SIZE; shift++) {
            String text = new CaesarCipher(shift).decrypt(encrypted);
            guesses.add(new Guess(shift, score(text), text));
        }

        guesses.sort(Comparator.comparingDouble(Guess::score));
        return guesses;
    }

    // Chi-squared test: how far are the real counts from the expected ones?
    private static double score(String text) {

        int[] counts = countLetters(text);
        int total = 0;

        for (int count : counts) {
            total += count;
        }

        if (total == 0) {
            throw new IllegalArgumentException("The text must contain letters.");
        }

        double score = 0;

        for (int i = 0; i < counts.length; i++) {
            double expected = total * ENGLISH[i] / 100;
            double difference = counts[i] - expected;
            score += difference * difference / expected;
        }

        return score;
    }

    public static int[] countLetters(String text) {

        int[] counts = new int[Cipher.ALPHABET_SIZE];

        for (char symbol : text.toCharArray()) {
            if (Cipher.isEnglishLetter(symbol)) {
                counts[Character.toUpperCase(symbol) - 'A']++;
            }
        }

        return counts;
    }

    // Print a bar chart of the letters that appear in the text.
    public static void printFrequencies(String text) {

        int[] counts = countLetters(text);

        for (int i = 0; i < counts.length; i++) {
            if (counts[i] > 0) {
                System.out.printf("  %c %3d %s%n", 'A' + i, counts[i], "#".repeat(Math.min(counts[i], 60)));
            }
        }
    }
}
