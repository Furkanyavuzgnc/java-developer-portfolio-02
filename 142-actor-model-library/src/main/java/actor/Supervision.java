// 142-Supervision.java
// Author: Furkan Yavuz Genç
// Description: Decides what happens when a child fails.

package actor;

import java.time.Duration;
import java.util.function.Function;

/*
 * "Let it crash": an actor does not try to repair itself after an unexpected
 * error, because its own data could be damaged. Its parent decides:
 *
 *   RESUME    go on with the next message, keep the data
 *   RESTART   go on with a new object, the waiting messages are kept
 *   STOP      give up
 *   ESCALATE  the parent fails too, and its own parent decides
 */
public record Supervision(Function<Throwable, Decision> decider, int maxRestarts, Duration period) {

    public enum Decision {
        RESUME, RESTART, STOP, ESCALATE
    }

    public static final Supervision STOP = of(_ -> Decision.STOP);
    public static final Supervision RESUME = of(_ -> Decision.RESUME);
    public static final Supervision ESCALATE = of(_ -> Decision.ESCALATE);

    // Too many restarts in this time: something is really broken, so stop.
    public static Supervision restart(int maxRestarts, Duration period) {
        return new Supervision(_ -> Decision.RESTART, maxRestarts, period);
    }

    // Different decisions for different errors
    public static Supervision of(Function<Throwable, Decision> decider) {
        return new Supervision(decider, 10, Duration.ofMinutes(1));
    }
}
