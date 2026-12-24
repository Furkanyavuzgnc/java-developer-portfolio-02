// 119-BoyerMoore.java
// Author: Furkan Yavuz Genç
// Description: Compares from right to left and often jumps over many
// characters without looking at them.

package search;

import java.util.Arrays;

public final class BoyerMoore implements StringSearcher {

    // A table for all 65,536 characters would be slow to create. Characters
    // with the same low 8 bits share an entry; the smaller jump is always safe.
    private static final int TABLE = 256;

    @Override
    public String name() {
        return "Boyer-Moore";
    }

    @Override
    public Matches find(String text, String pattern) {

        Matches matches = new Matches();
        int m = pattern.length();

        if (m == 0) {
            return matches;
        }

        int[] last = lastPositions(pattern);
        int[] goodSuffix = goodSuffixes(pattern);
        int start = 0;

        while (start <= text.length() - m) {

            int i = m - 1;

            while (i >= 0 && text.charAt(start + i) == pattern.charAt(i)) {
                i--;
            }

            if (i < 0) {
                matches.add(start);
                start += goodSuffix[0];
            } else {
                // Rule 1: move the pattern until this character fits.
                int badCharacter = i - last[text.charAt(start + i) % TABLE];
                // Rule 2: move until the part that already matched fits again.
                start += Math.max(goodSuffix[i + 1], badCharacter);
            }
        }

        return matches;
    }

    private static int[] lastPositions(String pattern) {

        int[] last = new int[TABLE];
        Arrays.fill(last, -1);

        for (int i = 0; i < pattern.length(); i++) {
            last[pattern.charAt(i) % TABLE] = i;
        }

        return last;
    }

    // shift[i] is the smallest jump when pattern[i..] matched, but the
    // character before it did not.
    private static int[] goodSuffixes(String pattern) {

        int m = pattern.length();
        int[] shift = new int[m + 1];
        int[] border = new int[m + 1];

        // Case 1: the matched part appears again further to the left.
        int i = m;
        int j = m + 1;
        border[i] = j;

        while (i > 0) {
            while (j <= m && pattern.charAt(i - 1) != pattern.charAt(j - 1)) {
                if (shift[j] == 0) {
                    shift[j] = j - i;
                }
                j = border[j];
            }
            border[--i] = --j;
        }

        // Case 2: only its end is also a beginning of the pattern.
        j = border[0];

        for (i = 0; i <= m; i++) {
            if (shift[i] == 0) {
                shift[i] = j;
            }
            if (i == j) {
                j = border[j];
            }
        }

        return shift;
    }
}
