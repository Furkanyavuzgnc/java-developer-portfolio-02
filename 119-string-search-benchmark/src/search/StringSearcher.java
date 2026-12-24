// 119-StringSearcher.java
// Author: Furkan Yavuz Genç
// Description: A string search algorithm. Every implementation finds all
// positions, also overlapping ones.

package search;

public interface StringSearcher {

    String name();

    // Returns the positions in ascending order.
    Matches find(String text, String pattern);
}
