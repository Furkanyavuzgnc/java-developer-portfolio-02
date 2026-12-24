// 119-RabinKarp.java
// Author: Furkan Yavuz Genç
// Description: Compares hash values first. The hash of the next position is
// calculated from the previous one.

package search;

public final class RabinKarp implements StringSearcher {

    private static final long BASE = 65_537;

    // A prime number below 2^31, so that a product of two numbers and the
    // base still fits into a long.
    private static final long MODULUS = 2_147_483_647;

    @Override
    public String name() {
        return "Rabin-Karp";
    }

    @Override
    public Matches find(String text, String pattern) {

        Matches matches = new Matches();
        int m = pattern.length();

        if (m == 0 || m > text.length()) {
            return matches;
        }

        long patternHash = 0;
        long textHash = 0;
        long highest = 1;

        for (int i = 0; i < m; i++) {
            patternHash = (patternHash * BASE + pattern.charAt(i)) % MODULUS;
            textHash = (textHash * BASE + text.charAt(i)) % MODULUS;
            if (i > 0) {
                highest = highest * BASE % MODULUS;
            }
        }

        for (int start = 0; ; start++) {

            // Different texts can have the same hash, so equality is checked.
            if (textHash == patternHash && text.startsWith(pattern, start)) {
                matches.add(start);
            }
            if (start + m >= text.length()) {
                return matches;
            }

            // Remove the first character and add the next one.
            long withoutFirst = textHash + MODULUS - text.charAt(start) * highest % MODULUS;
            textHash = (withoutFirst % MODULUS * BASE + text.charAt(start + m)) % MODULUS;
        }
    }
}
