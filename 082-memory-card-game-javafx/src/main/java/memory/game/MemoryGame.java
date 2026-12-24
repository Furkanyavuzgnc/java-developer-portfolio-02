// 082-MemoryGame.java
// Author: Furkan Yavuz Genç
// Description: The rules of the game: opening cards, comparing them and
// counting moves. It knows nothing about windows or animations.

package memory.game;

import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class MemoryGame {

    public enum Result {
        IGNORED, FIRST_CARD, MATCH, NO_MATCH
    }

    private final Difficulty difficulty;
    private final List<Card> cards = new ArrayList<>();
    private final ReadOnlyIntegerWrapper moves = new ReadOnlyIntegerWrapper();
    private final ReadOnlyIntegerWrapper foundPairs = new ReadOnlyIntegerWrapper();

    private Card first;
    private Card second;

    public MemoryGame(Difficulty difficulty, Random random) {

        this.difficulty = difficulty;

        for (int symbol = 0; symbol < difficulty.pairs(); symbol++) {
            cards.add(new Card(symbol));
            cards.add(new Card(symbol));
        }

        Collections.shuffle(cards, random);
    }

    // Open a card. Clicks are ignored while two wrong cards are still visible.
    public Result open(Card card) {

        if (second != null || card.getState() != Card.State.HIDDEN) {
            return Result.IGNORED;
        }

        card.setState(Card.State.OPEN);

        if (first == null) {
            first = card;
            return Result.FIRST_CARD;
        }

        moves.set(moves.get() + 1);

        if (first.symbol() == card.symbol()) {
            first.setState(Card.State.MATCHED);
            card.setState(Card.State.MATCHED);
            first = null;
            foundPairs.set(foundPairs.get() + 1);
            return Result.MATCH;
        }

        second = card;
        return Result.NO_MATCH;
    }

    // The view calls this after the player had some time to look at the cards.
    public void closeWrongCards() {

        if (second != null) {
            first.setState(Card.State.HIDDEN);
            second.setState(Card.State.HIDDEN);
            first = null;
            second = null;
        }
    }

    public boolean isWon() {
        return foundPairs.get() == difficulty.pairs();
    }

    // Three stars for an excellent memory, one for finishing at all.
    public int stars() {

        double movesPerPair = (double) moves.get() / difficulty.pairs();
        return movesPerPair <= 1.6 ? 3 : movesPerPair <= 2.4 ? 2 : 1;
    }

    public Difficulty difficulty() {
        return difficulty;
    }

    public List<Card> cards() {
        return Collections.unmodifiableList(cards);
    }

    public ReadOnlyIntegerProperty movesProperty() {
        return moves.getReadOnlyProperty();
    }

    public ReadOnlyIntegerProperty foundPairsProperty() {
        return foundPairs.getReadOnlyProperty();
    }
}
