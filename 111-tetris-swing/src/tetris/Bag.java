// 111-Bag.java
// Author: Furkan Yavuz Genç
// Description: Mixes all seven pieces before any piece comes again. Pure
// chance could leave out one piece for a very long time.

package tetris;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;

final class Bag {

    static final int PREVIEW = 3;

    private final Random random;
    private final Deque<Piece> pieces = new ArrayDeque<>();

    Bag(Random random) {
        this.random = random;
        refill();
    }

    Piece next() {
        Piece piece = pieces.removeFirst();
        refill();
        return piece;
    }

    private void refill() {
        while (pieces.size() < PREVIEW) {
            List<Piece> all = new ArrayList<>(Arrays.asList(Piece.values()));
            Collections.shuffle(all, random);
            pieces.addAll(all);
        }
    }

    List<Piece> preview() {
        return pieces.stream().limit(PREVIEW).toList();
    }
}
