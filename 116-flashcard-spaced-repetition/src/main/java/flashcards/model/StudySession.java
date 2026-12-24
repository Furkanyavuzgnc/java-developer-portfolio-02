// 116-StudySession.java
// Author: Furkan Yavuz Genç
// Description: The cards that have to be learned now. Forgotten cards come
// again at the end.

package flashcards.model;

import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public final class StudySession {

    private final Deque<Card> waiting;
    private final LocalDate today;
    private int reviews;

    public StudySession(List<Card> cards, LocalDate today) {
        this.waiting = new ArrayDeque<>(cards);
        this.today = today;
    }

    // Returns null when everything is done.
    public Card current() {
        return waiting.peekFirst();
    }

    // Returns the changed card, which must be saved.
    public Card rate(Rating rating) {

        Card card = waiting.removeFirst();
        Card changed = card.withSchedule(card.schedule().review(rating, today));
        reviews++;

        if (rating == Rating.AGAIN) {
            waiting.addLast(changed);
        }

        return changed;
    }

    public int remaining() {
        return waiting.size();
    }

    public int reviews() {
        return reviews;
    }
}
