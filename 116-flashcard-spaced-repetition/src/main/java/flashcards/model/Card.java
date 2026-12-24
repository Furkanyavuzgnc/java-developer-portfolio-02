// 116-Card.java
// Author: Furkan Yavuz Genç
// Description: A question with its answer.

package flashcards.model;

public record Card(long id, String deck, String front, String back, Schedule schedule) {

    public Card withSchedule(Schedule newSchedule) {
        return new Card(id, deck, front, back, newSchedule);
    }
}
