// 116-Rating.java
// Author: Furkan Yavuz Genç
// Description: How well an answer was known, with the quality number of the
// SM-2 algorithm.

package flashcards.model;

public enum Rating {

    AGAIN(1, "Again"),
    HARD(3, "Hard"),
    GOOD(4, "Good"),
    EASY(5, "Easy");

    private final int quality;
    private final String label;

    Rating(int quality, String label) {
        this.quality = quality;
        this.label = label;
    }

    public int quality() {
        return quality;
    }

    public String label() {
        return label;
    }
}
