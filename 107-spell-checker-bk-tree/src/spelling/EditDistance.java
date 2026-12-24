// 107-EditDistance.java
// Author: Furkan Yavuz Genç
// Description: The number of single changes that turn one word into another.
// Swapped neighbours count as one change.

package spelling;

public final class EditDistance {

    private EditDistance() {
    }

    // Levenshtein distance: insert, delete or replace one character.
    // Only two rows of the table are needed at the same time.
    public static int levenshtein(String a, String b) {

        int[] previous = new int[b.length() + 1];
        int[] current = new int[b.length() + 1];

        for (int j = 0; j <= b.length(); j++) {
            previous[j] = j;
        }

        for (int i = 1; i <= a.length(); i++) {
            current[0] = i;

            for (int j = 1; j <= b.length(); j++) {
                int replace = previous[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
                current[j] = Math.min(replace, 1 + Math.min(previous[j], current[j - 1]));
            }

            int[] swap = previous;
            previous = current;
            current = swap;
        }

        return previous[b.length()];
    }

    // "becuase" -> "because" is one typing mistake, but two changes for
    // Levenshtein. This is only used to sort suggestions: it breaks the
    // triangle inequality, which the BK-tree needs.
    public static int withSwaps(String a, String b) {

        int[][] table = new int[a.length() + 1][b.length() + 1];

        for (int i = 0; i <= a.length(); i++) {
            for (int j = 0; j <= b.length(); j++) {

                if (i == 0 || j == 0) {
                    table[i][j] = i + j;
                    continue;
                }

                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                table[i][j] = Math.min(table[i - 1][j - 1] + cost,
                        1 + Math.min(table[i - 1][j], table[i][j - 1]));

                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) {
                    table[i][j] = Math.min(table[i][j], table[i - 2][j - 2] + 1);
                }
            }
        }

        return table[a.length()][b.length()];
    }
}
