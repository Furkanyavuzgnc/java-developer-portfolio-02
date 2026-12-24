// 116-FlashcardTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the algorithm, the study session and the database.

package flashcards;

import flashcards.model.Card;
import flashcards.model.DeckInfo;
import flashcards.model.Rating;
import flashcards.model.Schedule;
import flashcards.model.StudySession;
import flashcards.storage.CardStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlashcardTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 1, 30);

    @TempDir
    private Path folder;

    @Test
    void goodAnswersMakeThePausesLonger() {

        Schedule schedule = Schedule.newCard(TODAY);
        int[] expected = {1, 6, 15, 38, 95};
        LocalDate day = TODAY;

        for (int days : expected) {
            schedule = schedule.review(Rating.GOOD, day);
            assertEquals(days, schedule.intervalDays());
            assertEquals(day.plusDays(days), schedule.due());
            day = schedule.due();
        }

        assertEquals(2.5, schedule.ease(), 1e-9);
    }

    @Test
    void theEaseFactorDependsOnTheRating() {
        Schedule schedule = Schedule.newCard(TODAY);
        assertEquals(2.6, schedule.review(Rating.EASY, TODAY).ease(), 1e-9);
        assertEquals(2.36, schedule.review(Rating.HARD, TODAY).ease(), 1e-9);
    }

    @Test
    void theEaseFactorAndTheIntervalHaveLimits() {

        Schedule hard = Schedule.newCard(TODAY);
        Schedule easy = hard;

        for (int i = 0; i < 100; i++) {
            hard = hard.review(Rating.HARD, TODAY);
            easy = easy.review(Rating.EASY, TODAY);
        }

        assertEquals(1.3, hard.ease(), 1e-9);
        assertEquals(3650, easy.intervalDays());
    }

    @Test
    void aForgottenCardStartsAgain() {
        Schedule schedule = Schedule.newCard(TODAY).review(Rating.GOOD, TODAY).review(Rating.GOOD, TODAY)
                .review(Rating.AGAIN, TODAY);
        assertTrue(schedule.isDue(TODAY));
        assertEquals(1, schedule.review(Rating.GOOD, TODAY).intervalDays());
        assertFalse(schedule.review(Rating.GOOD, TODAY).isDue(TODAY));
    }

    @Test
    void forgottenCardsComeAgainAtTheEnd() {

        Card a = new Card(1, "d", "a", "", Schedule.newCard(TODAY));
        Card b = new Card(2, "d", "b", "", Schedule.newCard(TODAY));
        StudySession session = new StudySession(List.of(a, b), TODAY);

        session.rate(Rating.AGAIN);
        assertEquals("b", session.current().front());
        session.rate(Rating.EASY);
        assertEquals("a", session.current().front());
        session.rate(Rating.GOOD);

        assertNull(session.current());
        assertEquals(3, session.reviews());
    }

    @Test
    void theDatabaseKeepsTheProgress() throws SQLException {

        Path file = folder.resolve("cards.db");

        try (CardStore store = new CardStore(file)) {
            Card card = store.add("It's \"special\"; DROP TABLE card", "ü 😀", "b", TODAY);
            store.add("Other", "a", "b", TODAY);
            store.saveSchedule(card.withSchedule(card.schedule().review(Rating.EASY, TODAY)));
        }

        try (CardStore store = new CardStore(file)) {

            String deck = "It's \"special\"; DROP TABLE card";
            assertEquals(List.of(new DeckInfo(deck, 1, 0), new DeckInfo("Other", 1, 1)), store.decks(TODAY));
            assertTrue(store.dueCards(deck, TODAY).isEmpty());

            Card card = store.dueCards(deck, TODAY.plusDays(1)).getFirst();
            assertEquals("ü 😀", card.front());
            assertEquals(2.6, card.schedule().ease(), 1e-9);

            store.delete(card.id());
            assertEquals(1, store.decks(TODAY).size());
        }
    }
}
