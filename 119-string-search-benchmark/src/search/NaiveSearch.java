// 119-NaiveSearch.java
// Author: Furkan Yavuz Genç
// Description: Compares the pattern at every position. Simple and often fast
// enough.

package search;

public final class NaiveSearch implements StringSearcher {

    @Override
    public String name() {
        return "Naive";
    }

    @Override
    public Matches find(String text, String pattern) {

        Matches matches = new Matches();
        int last = text.length() - pattern.length();

        for (int start = 0; start <= last && !pattern.isEmpty(); start++) {

            int i = 0;

            while (i < pattern.length() && text.charAt(start + i) == pattern.charAt(i)) {
                i++;
            }
            if (i == pattern.length()) {
                matches.add(start);
            }
        }

        return matches;
    }
}
