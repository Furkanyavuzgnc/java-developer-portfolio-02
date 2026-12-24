// 142-Worker.java
// Author: Furkan Yavuz Genç
// Description: Counts the words of a line. It crashes when the text is
// damaged.

package wordcount;

import actor.Actor;
import actor.ActorContext;
import actor.ActorRef;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class Worker implements Actor<Worker.Work> {

    record Work(Coordinator.Line line, ActorRef<Coordinator.Message> replyTo) {
    }

    @Override
    public void receive(Work work, ActorContext<Work> context) {

        Map<String, Integer> counts = new HashMap<>();

        for (String word : work.line().text().toLowerCase(Locale.ROOT).split("[^\\p{L}]+")) {
            if (!word.isEmpty()) {
                counts.merge(word, 1, Integer::sum);
            }
        }

        // There is no try/catch in this class. The supervisor handles it.
        if (work.line().text().contains("\uFFFD")) {
            throw new IllegalStateException("line " + work.line().number() + " is damaged");
        }

        work.replyTo().tell(new Coordinator.Counted(work.line().number(), counts));
    }
}
