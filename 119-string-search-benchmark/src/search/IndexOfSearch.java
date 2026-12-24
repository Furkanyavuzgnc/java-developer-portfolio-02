// 119-IndexOfSearch.java
// Author: Furkan Yavuz Genç
// Description: The method of the Java library as a reference. The JVM
// replaces it with special processor instructions.

package search;

public final class IndexOfSearch implements StringSearcher {

    @Override
    public String name() {
        return "String.indexOf";
    }

    @Override
    public Matches find(String text, String pattern) {

        Matches matches = new Matches();

        if (pattern.isEmpty()) {
            return matches;
        }

        for (int i = text.indexOf(pattern); i >= 0; i = text.indexOf(pattern, i + 1)) {
            matches.add(i);
        }

        return matches;
    }
}
