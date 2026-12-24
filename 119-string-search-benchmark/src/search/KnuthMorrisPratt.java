// 119-KnuthMorrisPratt.java
// Author: Furkan Yavuz Genç
// Description: Never goes back in the text. After a mismatch, a table tells
// how much of the pattern still fits.

package search;

public final class KnuthMorrisPratt implements StringSearcher {

    @Override
    public String name() {
        return "Knuth-Morris-Pratt";
    }

    @Override
    public Matches find(String text, String pattern) {

        Matches matches = new Matches();

        if (pattern.isEmpty()) {
            return matches;
        }

        int[] borders = borders(pattern);
        int matched = 0;

        for (int i = 0; i < text.length(); i++) {

            while (matched > 0 && text.charAt(i) != pattern.charAt(matched)) {
                matched = borders[matched - 1];
            }
            if (text.charAt(i) == pattern.charAt(matched)) {
                matched++;
            }
            if (matched == pattern.length()) {
                matches.add(i - matched + 1);
                matched = borders[matched - 1];
            }
        }

        return matches;
    }

    /*
     * borders[i] is the length of the longest beginning of the pattern that is
     * also the end of pattern[0..i]:
     *
     *   pattern:  a b a b c
     *   borders:  0 0 1 2 0
     */
    static int[] borders(String pattern) {

        int[] borders = new int[pattern.length()];
        int length = 0;

        for (int i = 1; i < pattern.length(); i++) {
            while (length > 0 && pattern.charAt(i) != pattern.charAt(length)) {
                length = borders[length - 1];
            }
            if (pattern.charAt(i) == pattern.charAt(length)) {
                length++;
            }
            borders[i] = length;
        }

        return borders;
    }
}
