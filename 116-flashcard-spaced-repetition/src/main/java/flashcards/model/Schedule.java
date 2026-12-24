// 116-Schedule.java
// Author: Furkan Yavuz Genç
// Description: The learning state of a card and the SM-2 algorithm that
// plans the next review.

package flashcards.model;

import java.time.LocalDate;

/*
 * SM-2 was developed by Piotr Wozniak in 1987. The idea: every successful
 * review makes the pause before the next one longer. The ease factor tells how
 * much longer. Difficult cards get a smaller factor and appear more often.
 */
public record Schedule(int repetitions, double ease, int intervalDays, LocalDate due) {

    private static final double START_EASE = 2.5;
    private static final double MIN_EASE = 1.3;

    // About ten years. More would only cause overflows.
    private static final int MAX_INTERVAL = 3650;

    public static Schedule newCard(LocalDate today) {
        return new Schedule(0, START_EASE, 0, today);
    }

    public Schedule review(Rating rating, LocalDate today) {

        // Forgotten: start again, but keep the ease factor. The card is due
        // again on the same day.
        if (rating == Rating.AGAIN) {
            return new Schedule(0, ease, 0, today);
        }

        int next = switch (repetitions) {
            case 0 -> 1;
            case 1 -> 6;
            default -> (int) Math.min(MAX_INTERVAL, Math.round(intervalDays * ease));
        };

        int missing = 5 - rating.quality();
        double newEase = Math.max(MIN_EASE, ease + 0.1 - missing * (0.08 + missing * 0.02));

        return new Schedule(repetitions + 1, newEase, next, today.plusDays(next));
    }

    public boolean isDue(LocalDate today) {
        return !due.isAfter(today);
    }
}
